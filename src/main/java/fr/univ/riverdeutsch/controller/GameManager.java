package fr.univ.riverdeutsch.controller;

import fr.univ.riverdeutsch.logic.PokerEvaluator;
import fr.univ.riverdeutsch.logic.PowerEngine;
import fr.univ.riverdeutsch.logic.RoundManager;
import fr.univ.riverdeutsch.model.Board;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;

import java.io.Serializable;
import java.util.*;

public class GameManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Board board;
    private final List<Player> players;
    private final PowerEngine powerEngine;
    private final RoundManager roundManager;

    // transient : cet attribut ne sera pas sérialisé/envoyé sur le réseau
    private transient GameEventListener gameEventListener;

    private int currentPlayerIndex;
    private boolean snapEnabled = false;
    private Card pendingCard = null;
    private Player deutschCaller = null;
    private int roundCount = 0;
    private Integer firstSelectedCardIndex = null;

    // Mémoire centrale des cartes que chaque joueur a le droit de voir (pour mode réseau)
    private Map<String, List<Card>> visibleCardsMap = new HashMap<>();

    // Stocke le choix de chaque joueur pour la phase d'annonce (utiliser la rivière ou non)
    private Map<String, Boolean> riverChoices = new HashMap<>();

    public GameManager() {
        this.board = new Board();
        this.players = new ArrayList<>();
        this.powerEngine = new PowerEngine();
        this.roundManager = new RoundManager();
        this.currentPlayerIndex = 0;
    }

    public enum GameState {
        NORMAL,
        WAITING_FOR_POWER_TARGET,
        ANNOUNCEMENT // Attente des choix de la phase d'annonce (après Deutsch)
    }

    private GameState currentState = GameState.NORMAL;
    private Card activePowerCard = null;

    // GETTERS
    public Board getBoard() { return this.board; }
    public List<Player> getPlayers() { return this.players; }
    public Player getCurrentPlayer() { return players.isEmpty() ? null : players.get(currentPlayerIndex); }
    public Card getPendingCard() { return this.pendingCard; }
    public GameState getCurrentState() { return this.currentState; }
    public Card getActivePowerCard() { return this.activePowerCard; }
    public Map<String, List<Card>> getVisibleCardsMap() { return this.visibleCardsMap; }
    public Map<String, Boolean> getRiverChoices() { return this.riverChoices; }

    // SETTERS
    public void setGameEventListener(GameEventListener listener) {
        this.gameEventListener = listener;
    }

    // LOGIQUE DU JEU
    public void addPlayer(Player player) {
        if (player != null && players.size() < 4) players.add(player);
    }

    public void startNewGame() {
        this.roundCount = 0;
        this.currentPlayerIndex = 0;
        this.snapEnabled = false;
        this.deutschCaller = null;
        this.pendingCard = null;

        // Réinitialiser les points
        for (Player p : players) {
            p.addGamePoints(-p.getTotalGamePoints());
            p.setNextRoundBonus(PokerEvaluator.HandType.NONE);
        }

        board.initializeBoard();
        startNewRound();
    }

    public void nextTurn() {
        if (players.isEmpty()) return;
        int nextIndex = (currentPlayerIndex + 1) % players.size();
        currentPlayerIndex = nextIndex;

        if (gameEventListener != null) {
            gameEventListener.onTurnChanged(getCurrentPlayer());
        }
    }

    // Démarre la phase d'annonce : toutes les cartes sont révélées, on attend les votes
    public void startAnnouncementPhase() {
        this.currentState = GameState.ANNOUNCEMENT;

        for (Player p : players) {
            for (Card c : p.getHand()) c.setFaceUp(true);
        }
        for (Card c : board.getRiver()) c.setFaceUp(true);

        if (gameEventListener != null) {
            gameEventListener.onGameMessage("PHASE D'ANNONCE : UTILISEZ-VOUS LA RIVIÈRE ?", "WARNING");
        }
    }

    // Réception du choix d'un joueur concernant la rivière
    public void submitRiverChoice(Player player, boolean useRiver) {
        this.riverChoices.put(player.getName(), useRiver);

        if (this.riverChoices.size() == this.players.size()) {
            chechVictory();
        }
    }

    public List<Card> getInitialPeekCard(Player player, int count) {
        if (player == null || player.getHand().isEmpty()) return Collections.emptyList();
        List<Card> hand = player.getHand();
        int actualCount = Math.min(count, hand.size());
        return new ArrayList<>(hand.subList(0, actualCount));
    }

    // Les pouvoirs
    public List<Card> applyCardPower(Card card, Integer myCardIndex, Integer targetPlayerIndex, Integer targetCardIndex, Integer riverIndex) {
        boolean targetWasProtected = false;
        boolean targetHasGodMod = false;
        Player target = null;
        if (targetPlayerIndex != null && targetPlayerIndex >= 0 && targetPlayerIndex < players.size()) {
            target = players.get(targetPlayerIndex);
            targetWasProtected = target.getisProtected();
            targetHasGodMod = (target.getNextRoundBonus() == PokerEvaluator.HandType.CARRE);
        }

        List<Card> result = powerEngine.handlePower(
                card, getCurrentPlayer(), players, board,
                myCardIndex, targetPlayerIndex, targetCardIndex, riverIndex
        );

        if (gameEventListener != null) {
            Player notifyTarget = (targetPlayerIndex != null) ? players.get(targetPlayerIndex) : null;
            gameEventListener.onPowerExecuted(card, getCurrentPlayer(), notifyTarget);

            if (card.getPower() == Card.Power.ATTACK && targetHasGodMod) {
                gameEventListener.onGameMessage("⚡ GOD MOD ! " + notifyTarget.getName() + " est intouchable !", "WARNING");
            } else if (targetWasProtected && target != null && !target.getisProtected()) {
                gameEventListener.onGameMessage("🛡️ BOUCLIER ! L'attaque contre " + target.getName() + " est bloquée.", "SUCCESS");
            }
            if (card.getPower() == Card.Power.SWAP && notifyTarget != null) {
                gameEventListener.onGameMessage("🔄 ÉCHANGE ! " + getCurrentPlayer().getName() +
                        " a volé une carte à " + notifyTarget.getName(), "INFO");
            }
        }
        return result;
    }

    // ROUND ET BONUS
    public void startNewRound() {
        if (roundCount >= 4) {
            endGame();
            return;
        }

        this.snapEnabled = false;
        this.deutschCaller = null;
        this.pendingCard = null;
        this.riverChoices.clear();
        this.currentState = GameState.NORMAL;

        roundManager.resetForNewRound(board, players);
        board.initializeBoard();
        roundManager.distributeInitialCards(board, players);

        // Calcul des cartes visibles par joueur au début de la manche
        this.visibleCardsMap.clear();
        Map<Player, List<Card>> allPeeks = new HashMap<>();

        for (Player player : players) {
            int cardsToReveal = roundManager.getPeekCount(player);
            List<Card> cardsToShow = new ArrayList<>(getInitialPeekCard(player, cardsToReveal));

            // Bonus PAIR : voir la première carte de la rivière
            Card bonusRiver = roundManager.getBonusRiverCard(player, board);
            if (bonusRiver != null) {
                cardsToShow.add(bonusRiver);
            }

            this.visibleCardsMap.put(player.getName(), cardsToShow);
            allPeeks.put(player, cardsToShow);
        }

        if (gameEventListener != null) {
            gameEventListener.onRoundStarted(roundCount, allPeeks);
            gameEventListener.onTurnChanged(getCurrentPlayer());
        }
        System.out.println("Manche prête. Le Snap sera activé après la première action.");
        roundManager.clearBonuses(players);
        roundCount++;
    }

    // ACTIONS JEU
    public Card playerDrawsFromDeck(Player player) {
        if (!player.equals(getCurrentPlayer()) || pendingCard != null || currentState != GameState.NORMAL) {
            return null;
        }
        this.snapEnabled = false;

        Card drawn = safeDraw();
        if (drawn != null) {
            this.pendingCard = drawn;
            this.snapEnabled = true;
        }
        return drawn;
    }

    private Card safeDraw() {
        if (board.isDeckEmpty()) {
            System.out.println("Empty deck ! Remélange de la défausse...");
            board.reshuffleDiscardIntoDeck();
        }
        return board.drawFromDeck();
    }

    public void discardPendingCard() {
        if (pendingCard == null) return;

        board.addToDiscard(pendingCard);
        this.snapEnabled = true;
        pendingCard = null;
        nextTurn();
    }

    public void replaceCardWithPending(int cardIndexInHand) {
        if (pendingCard == null) return;

        Player p = getCurrentPlayer();
        Card oldCard = p.getHand().get(cardIndexInHand);

        p.getHand().set(cardIndexInHand, pendingCard);
        board.addToDiscard(oldCard);
        this.snapEnabled = true;
        pendingCard = null;

        // Le pouvoir est sur la carte remplacée (oldCard)
        if (oldCard.getPower() != Card.Power.NONE) {
            this.currentState = GameState.WAITING_FOR_POWER_TARGET;
            this.activePowerCard = oldCard;

            if (gameEventListener != null) {
                gameEventListener.onPowerExecuted(oldCard, p, null);
                gameEventListener.onGameMessage("CHOISISSEZ UNE CIBLE POUR LE POUVOIR", "INFO");
            }
        } else {
            nextTurn();
        }
    }

    public void handleTargetSelected(Integer targetPlayerIndex, Integer targetCardIndex, Integer riverIndex) {
        if (currentState != GameState.WAITING_FOR_POWER_TARGET || activePowerCard == null) return;

        Card.Power power = activePowerCard.getPower();

        // SWAP : sélection en deux étapes
        if (power == Card.Power.SWAP) {
            if (firstSelectedCardIndex == null) {
                if (targetPlayerIndex != null && targetPlayerIndex == currentPlayerIndex) {
                    this.firstSelectedCardIndex = targetCardIndex;
                    if (gameEventListener != null) {
                        gameEventListener.onGameMessage("CARTE SÉLECTIONNÉE. MAINTENANT, CHOISISSEZ LA CIBLE !", "INFO");
                    }
                } else {
                    if (gameEventListener != null) gameEventListener.onGameMessage("CHOISISSEZ D'ABORD UNE DE VOS CARTES !", "WARNING");
                }
                return;
            }

            if (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex) {
                applyCardPower(activePowerCard, firstSelectedCardIndex, targetPlayerIndex, targetCardIndex, null);
                finalizePower();
                nextTurn();
            } else {
                if (gameEventListener != null) gameEventListener.onGameMessage("CLIQUEZ SUR UN ADVERSAIRE !", "WARNING");
            }
            return;
        }

        // AUTRES POUVOIRS
        boolean isValid = switch (power) {
            case PEEK_RIVER -> (riverIndex != null);
            case PEEK_OPPONENT -> (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex);
            case PEEK -> (riverIndex != null || (targetPlayerIndex != null && targetCardIndex != null));
            case ATTACK -> (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex);
            default -> false;
        };

        if (isValid) {
            List<Card> revealedCards = applyCardPower(activePowerCard, null, targetPlayerIndex, targetCardIndex, riverIndex);
            boolean isPeekPower = power == Card.Power.PEEK || power == Card.Power.PEEK_OPPONENT || power == Card.Power.PEEK_RIVER;

            if (isPeekPower) {
                if (revealedCards != null && !revealedCards.isEmpty()) {
                    // Mémoriser les cartes vues dans visibleCardsMap pour la sérialisation réseau
                    visibleCardsMap.computeIfAbsent(getCurrentPlayer().getName(), k -> new ArrayList<>())
                            .addAll(revealedCards);

                    if (gameEventListener != null) {
                        gameEventListener.onCardsRevealed(revealedCards);
                        // La vue appellera concludePowerVision() après l'affichage temporaire
                    } else {
                        finalizePower();
                        nextTurn();
                    }
                } else {
                    finalizePower();
                    nextTurn();
                }
            } else {
                finalizePower();
                nextTurn();
            }
        }
    }

    private void finalizePower() {
        this.currentState = GameState.NORMAL;
        this.activePowerCard = null;
        this.firstSelectedCardIndex = null;
    }

    public boolean checkSnap(Player player, int cardIndex) {
        if (!snapEnabled || currentState != GameState.NORMAL) {
            System.out.println("Snap refusé : Manche en cours d'initialisation.");
            return false;
        }
        if (board.getDiscardPile().isEmpty()) return false;

        if (cardIndex < 0 || cardIndex >= player.getHandSize()) return false;
        Card playerCard = player.getHand().get(cardIndex);
        Card topDiscard = board.getDiscardPile().peek();

        if (playerCard.getRank() == topDiscard.getRank()) {
            player.getHand().remove(cardIndex);
            board.addToDiscard(playerCard);

            System.out.println("SNAP ! " + player.getName() + " se débarrasse de son " + playerCard.getRank());
            if (gameEventListener != null) {
                gameEventListener.onGameMessage("🔥 SNAP ! " + player.getName() + " est rapide !", "SUCCESS");
                gameEventListener.onPowerExecuted(playerCard, player, null);
            }
            return true;
        } else {
            System.out.println("RATÉ ! Pénalité pour " + player.getName());

            Card penalty = board.drawFromDeck();
            if (penalty != null) {
                penalty.setFaceUp(false);
                player.addCard(penalty);
                if (gameEventListener != null) {
                    gameEventListener.onGameMessage("❌ RATÉ ! Pénalité pour " + player.getName(), "WARNING");
                }
            }
            return false;
        }
    }

    public void declareDeutsch(Player player) {
        if (deutschCaller != null) {
            System.out.println("Le Deutsch a déjà été appelé !");
            return;
        }
        if (!player.equals(getCurrentPlayer())) {
            System.out.println("Ce n'est pas ton tour !");
            return;
        }

        player.callDeutsch();
        this.deutschCaller = player;
        System.out.println("DEUTSCH ! " + player.getName() + " arrête la manche immédiatement.");

        // Passe directement en phase d'annonce (toutes les cartes révélées, vote rivière)
        startAnnouncementPhase();
    }

    // FIN DE JEU
    public void chechVictory() {
        record PlayerScore(Player player, int score) {}
        List<PlayerScore> scores = new ArrayList<>();

        for (Player p : players) {
            // Utiliser la rivière seulement si le joueur a voté OUI (par défaut : oui)
            boolean useRiver = riverChoices.getOrDefault(p.getName(), true);
            List<Card> riverToUse = useRiver ? board.getRiver() : Collections.emptyList();

            int roundScore = PokerEvaluator.calculateFinalWeight(p.getHand(), riverToUse);
            scores.add(new PlayerScore(p, roundScore));
            p.setLastRoundScore(roundScore);
        }

        scores.sort((a, b) -> {
            if (a.score != b.score) return Integer.compare(a.score, b.score);
            return PokerEvaluator.compareEqualScores(a.player.getHand(), b.player.getHand()) == 1 ? -1 : 1;
        });
        Player winner = scores.get(0).player;

        if (deutschCaller != null && !deutschCaller.equals(winner)) {
            System.out.println("DEUTSCH raté ! " + deutschCaller.getName() + " Pénalité +10 points");
            deutschCaller.setLastRoundScore(deutschCaller.getLastRoundScore() + 10);
            deutschCaller.addGamePoints(10);
        }

        // Points de classement fixes (0, 5, 10, 15)
        int[] rankingPoints = {0, 5, 10, 15};
        for (int i = 0; i < scores.size(); i++) {
            Player p = scores.get(i).player;
            int pointsToAssign = (i < rankingPoints.length) ? rankingPoints[i] : 15;
            p.addGamePoints(pointsToAssign);

            System.out.println((i + 1) + ". " + p.getName() +
                    " | Score manche: " + scores.get(i).score +
                    " | Points gagnés: +" + pointsToAssign +
                    " | Total: " + p.getTotalGamePoints());
        }

        roundManager.evaluateAndAssignBonuses(players, board);

        if (gameEventListener != null) {
            List<Player> rankedPlayers = scores.stream().map(PlayerScore::player).toList();
            gameEventListener.onRoundEnded(rankedPlayers);
        }
    }

    public void endGame() {
        if (players.isEmpty()) return;
        for (Player player : players) {
            System.out.println("Player : " + player.getName() +
                    " | Score total : " + player.getTotalGamePoints());
        }
        Player winner = players.stream()
                .min((p1, p2) -> Integer.compare(p1.getTotalGamePoints(), p2.getTotalGamePoints()))
                .orElse(players.get(0));

        System.out.println("LA PARTIE EST FINIE ! Le grand gagnant est : " + winner.getName());
        if (gameEventListener != null) {
            gameEventListener.onGameEnded(winner);
        }
    }

    public void concludePowerVision() {
        finalizePower();
        nextTurn();
    }
}
