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
    
    // transient indique que cet attribut ne sera pas envoyé sur le réseau
    private transient GameEventListener gameEventListener;
    
    //le listener est un objet qui va permettre de faire le lien entre le controller et la view, il va permettre de notifier la view des changements d'état du jeu pour que la view puisse se mettre à jour en conséquence.
    //C'est une interface qui va être implémentée par la view et qui va contenir des méthodes comme onTurnChanged, onRoundStarted, onRoundEnded, onGameEnded, onPowerExecuted, onGameMessage, etc...
    // Ces méthodes vont être appelées par le controller pour notifier la view des changements d'état du jeu.

    private int currentPlayerIndex;
    private boolean snapEnabled = false;
    private Card pendingCard = null;
    private Player deutschCaller = null;
    private int roundCount = 0;
    private Integer firstSelectedCardIndex = null; //pour le swap plus tard dans handleTargetSelected.

    // Mémoire centrale des cartes que chaque joueur a le droit de voir
    private Map<String, List<Card>> visibleCardsMap = new HashMap<>();
    
    // NOUVEAU : Stocke le choix de chaque joueur pour la phase d'annonce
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
        ANNOUNCEMENT // NOUVEAU : État d'attente des choix pour la rivière
    }

    private GameState currentState = GameState.NORMAL;
    private Card activePowerCard = null;

    // GETTERS
    public Board getBoard() { return this.board; }
    public List<Player> getPlayers() { return this.players; }
    public Player getCurrentPlayer() { return players.isEmpty() ?  null : players.get(currentPlayerIndex); }
    public Card getPendingCard(){ return this.pendingCard; }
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
        
        // On s'assure que tout le monde est à 0 au tout début de la partie
        for(Player p : players) {
            p.addGamePoints(-p.getTotalGamePoints());
            p.setNextRoundBonus(PokerEvaluator.HandType.NONE); // Pas de bonus au tout début
        }

        board.initializeBoard();
        startNewRound(); // --> le initial peek est la dedans.
    }

    public void nextTurn() {
        if (players.isEmpty()) return;
        int nextIndex = (currentPlayerIndex + 1) % players.size(); // modulo pour jamais dépasser le handsize.
        Player nextPlayer = players.get(nextIndex);

        currentPlayerIndex = nextIndex;

        if (gameEventListener != null) {
            gameEventListener.onTurnChanged(getCurrentPlayer());
        }
    }

    // NOUVEAU : Démarrer la phase d'annonce et révéler les cartes
    public void startAnnouncementPhase() {
        this.currentState = GameState.ANNOUNCEMENT;
        
        // Tout le monde retourne ses cartes
        for (Player p : players) {
            for (Card c : p.getHand()) c.setFaceUp(true);
        }
        // La rivière est révélée
        for (Card c : board.getRiver()) c.setFaceUp(true);

        if (gameEventListener != null) {
            gameEventListener.onGameMessage("PHASE D'ANNONCE : UTILISEZ-VOUS LA RIVIÈRE ?", "WARNING");
        }
    }

    // NOUVEAU : Réception du choix d'un joueur
    public void submitRiverChoice(Player player, boolean useRiver) {
        this.riverChoices.put(player.getName(), useRiver);
        
        // Si tout le monde a voté, on calcule les scores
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
    public List<Card> applyCardPower(Card card, Integer myCardIndex, Integer targetPlayerIndex, Integer targetCardIndex, Integer riverIndex){
        boolean targetWasProtected = false;
        boolean targetHasGodMod = false;
        Player target = null;
        if (targetPlayerIndex != null && targetPlayerIndex >= 0 && targetPlayerIndex < players.size()) {
            target = players.get(targetPlayerIndex);
            targetWasProtected = target.getisProtected();
        }

        List<Card> result = powerEngine.handlePower(
                card, getCurrentPlayer(), players, board,
                myCardIndex, targetPlayerIndex, targetCardIndex, riverIndex
        );

        if (gameEventListener != null) {
            target = (targetPlayerIndex != null) ? players.get(targetPlayerIndex) : null;
            gameEventListener.onPowerExecuted(card, getCurrentPlayer(), target);

            // CAS 1 : L'attaque échoue à cause du BOUCLIER (Deux Paires)
            if (targetWasProtected && !target.getisProtected()) {
                gameEventListener.onGameMessage("🛡️ BOUCLIER ! L'attaque contre " + target.getName() + " est bloquée.", "SUCCESS");
            }
            // CAS 2 : Notification simple pour l'échange (Valet)
            if (card.getPower() == Card.Power.SWAP) {
                gameEventListener.onGameMessage("🔄 ÉCHANGE ! " + getCurrentPlayer().getName() + " a volé une carte à " + target.getName(), "INFO");
            }
        }
        return result;
    }

    //ROUND ET BONUS
    public void startNewRound() {
        if (roundCount >= 4){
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

        this.visibleCardsMap.clear();

        // --- NOUVEAU : APPLICATION DES BONUS DE LA MANCHE PRÉCÉDENTE ---
        for (Player player : players ){
            List<Card> cardsToShow = new ArrayList<>();
            
            // On vérifie les bonus de vision sur sa propre main (Brelan ou Full)
            if (player.getNextRoundBonus() == PokerEvaluator.HandType.BRELAN) {
                cardsToShow.addAll(getInitialPeekCard(player, 2)); // REVEAL
            } else if (player.getNextRoundBonus() == PokerEvaluator.HandType.FULL) {
                cardsToShow.addAll(getInitialPeekCard(player, 3)); // MEGA REVEAL
            } else {
                cardsToShow.addAll(getInitialPeekCard(player, 1)); // Normal
            }

            // Si le joueur a le PING (Paire), on l'autorise à voir la première carte de la rivière
            if (player.getNextRoundBonus() == PokerEvaluator.HandType.PAIR) {
                if (!board.getRiver().isEmpty()) {
                    cardsToShow.add(board.getRiver().get(0));
                }
            }
            
            // Si le joueur a le Bouclier (Double Paire)
            if (player.getNextRoundBonus() == PokerEvaluator.HandType.TWO_PAIRS) {
                player.setProtected(true);
            }

            // On enregistre les cartes que le joueur a le droit de voir sur son écran
            this.visibleCardsMap.put(player.getName(), cardsToShow);
            
            // On consomme le bonus pour qu'il ne dure qu'une seule manche
            player.setNextRoundBonus(PokerEvaluator.HandType.NONE);
        }
        
        if (gameEventListener != null) {
            gameEventListener.onRoundStarted(roundCount, null);
            gameEventListener.onTurnChanged(getCurrentPlayer());
        }
        System.out.println("Manche prête. Le Snap sera activé après la première action.");
        roundCount ++;
    }

    //ACTIONS JEU
    public Card playerDrawsFromDeck(Player player) {
        if (!player.equals(getCurrentPlayer()) || pendingCard != null || currentState != GameState.NORMAL) {
            return null;
        }
        this.snapEnabled = false;
        Card drawn = safeDraw();
        if (drawn != null) {
            this.pendingCard = drawn;
        }
        return drawn;
    }

    private Card safeDraw() {
        if (board.isDeckEmpty()) {
            System.out.println(" Empty deck ! Remélange de la défausse...");
            board.reshuffleDiscardIntoDeck();
        }
        
        Card drawn = board.drawFromDeck();
        
        if (drawn == null) {
            int randomRank = (int) ((Math.random() * 13) + 1);
            String[] suits = {"Heart", "Square", "Club", "Clover"};
            String randomSuit = suits[(int) (Math.random() * 4)];
            drawn = new Card(randomRank, randomSuit);
            System.out.println("Génération d'une carte infinie de secours !");
        }
        
        return drawn;
    }

    //mise en place d'un système de pendingCard pour gérer le fait que le joueur doit choisir entre jeter la carte ou remplacer une carte de sa main par la carte piochée,
    // et que tant qu'il n'a pas fait ce choix, il ne peut pas faire d'autres actions (comme appeler snap ou deutsch).
    public void discardPendingCard() {
        if (pendingCard == null) return;
        Player p = getCurrentPlayer();

        Card discardedCard = pendingCard;
        board.addToDiscard(discardedCard);
        this.snapEnabled = true;
        pendingCard = null;

        // ici on regarde le pouvoir
        if (discardedCard.getPower() != Card.Power.NONE) {
            // on bloque le jeu le temps d'appliquer
            this.currentState = GameState.WAITING_FOR_POWER_TARGET;
            this.activePowerCard = discardedCard;

            //  prévient la vue qu'on attend un choix
            if (gameEventListener != null) {
                gameEventListener.onPowerExecuted(discardedCard, p, null);
                gameEventListener.onGameMessage("CHOISISSEZ UNE CIBLE POUR LE POUVOIR", "INFO");
            }
        } else {
            // passe au tour suivant normalement
            nextTurn();
        }
    }

    public void replaceCardWithPending(int cardIndexInHand) {
        if (pendingCard == null) return;
        Player p = getCurrentPlayer();
        Card oldCard = p.getHand().get(cardIndexInHand);

        // action
        p.getHand().set(cardIndexInHand, pendingCard);
        board.addToDiscard(oldCard);
        this.snapEnabled = true;
        pendingCard = null;

        // PAS ACTION DE CARTE, donc pas de pouvoir à appliquer
        nextTurn();
    }

    public void handleTargetSelected(Integer targetPlayerIndex, Integer targetCardIndex, Integer riverIndex) {
        if (currentState != GameState.WAITING_FOR_POWER_TARGET || activePowerCard == null) return;

        Card.Power power = activePowerCard.getPower();

        // le swap ici
        if (power == Card.Power.SWAP) {
            // on doit cliquer sur la carte de notre main (a voir je suis pas sur, est ce que entre deux adversaires possibles ???)
            if (firstSelectedCardIndex == null) {
                if (targetPlayerIndex != null && targetPlayerIndex == currentPlayerIndex) {
                    this.firstSelectedCardIndex = targetCardIndex;
                    if (gameEventListener != null) gameEventListener.onGameMessage("CARTE SÉLECTIONNÉE. MAINTENANT, CHOISISSEZ LA CIBLE !", "INFO");
                } else {
                    if (gameEventListener != null) gameEventListener.onGameMessage("CHOISISSEZ D'ABORD UNE DE VOS CARTES !", "WARNING");
                }
                return;
            }

            // Étape 2 : on doit cliquer sur la carte d'un adversaire
            if (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex) {
                applyCardPower(activePowerCard, firstSelectedCardIndex, targetPlayerIndex, targetCardIndex, null);
                finalizePower();
                nextTurn(); // on passe au suivant du coup
            } else {
                if (gameEventListener != null) gameEventListener.onGameMessage("CLIQUEZ SUR UN ADVERSAIRE !", "WARNING");
            }
            return;
        }

        // AUTRES POUVOIRS (DAME, AS, 7, 8, 9, 10)
        // la logique normal
        boolean isValid = switch (power) {
            case PEEK_RIVER -> (riverIndex != null);
            case PEEK_OPPONENT -> (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex);
            case PEEK -> (targetPlayerIndex != null && targetPlayerIndex == currentPlayerIndex);
            case ATTACK -> (targetPlayerIndex != null && targetPlayerIndex != currentPlayerIndex);
            default -> false;
        };

        if (isValid) {
            List<Card> revealedCards = applyCardPower(activePowerCard, null, targetPlayerIndex, targetCardIndex, riverIndex);
            boolean isPeekPower = power == Card.Power.PEEK || power == Card.Power.PEEK_OPPONENT || power == Card.Power.PEEK_RIVER;

            if (isPeekPower) {
                if (revealedCards != null && !revealedCards.isEmpty()) {
                    visibleCardsMap.computeIfAbsent(getCurrentPlayer().getName(), k -> new ArrayList<>()).addAll(revealedCards);
                }
                finalizePower();
                nextTurn();
            } else {
                // Pour les autres pouvoirs (ATTACK), on finalise et on passe au tour suivant.
                finalizePower();
                nextTurn();
            }
        }
    }

    /** Méthode pour nettoyer après un pouvoir */
    private void finalizePower() {
        this.currentState = GameState.NORMAL;
        this.activePowerCard = null;
        this.firstSelectedCardIndex = null;
    }

    public boolean checkSnap(Player player, int cardIndex) {
        if (currentState != GameState.NORMAL || board.getDiscardPile().isEmpty()) {
            return false;
        }

        if (cardIndex < 0 || cardIndex >= player.getHandSize()) return false;
        Card playerCard = player.getHand().get(cardIndex);
        Card topDiscard = board.getDiscardPile().peek(); //regarde la carte du dessus

        if (playerCard.getRank() == topDiscard.getRank()) {
            player.getHand().remove(cardIndex);
            board.addToDiscard(playerCard);     //va au sommet de la pile

            System.out.println("SNAP ! " + player.getName() + " se débarrasse de son " + playerCard.getRank());
            if (gameEventListener != null) {
                gameEventListener.onGameMessage("🔥 SNAP ! " + player.getName() + " a jeté son " + playerCard.getRank(), "SUCCESS");
            }
            return true;
        } else {
            System.out.println("RATÉ ! Pénalité (+2 cartes) pour " + player.getName());

            for (int i = 0; i < 2; i++) {
                Card penalty = safeDraw();
                if (penalty != null) {
                    penalty.setFaceUp(false);
                    player.addCard(penalty);
                }
            }
            if (gameEventListener != null) {
                gameEventListener.onGameMessage("❌ RATÉ ! +2 Cartes de pénalité pour " + player.getName(), "WARNING");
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

        player.callDeutsch(); // Met hasCalledDeutsch à true dans l'objet Player
        this.deutschCaller = player;
        System.out.println("DEUTSCH ! " + player.getName() + " arrête la manche immédiatement.");
        
        // MODIFICATION : On arrête la manche et on passe en annonce IMMÉDIATEMENT
        startAnnouncementPhase();
    }

    //FIN DE JEU
    public void chechVictory() {
        record PlayerScore(Player player, int score) { }
        List<PlayerScore> scores = new ArrayList<>();

        for (Player p : players) {
            // On utilise la rivière SEULEMENT si le joueur a dit OUI
            boolean useRiver = riverChoices.getOrDefault(p.getName(), false);
            List<Card> riverToUse = useRiver ? board.getRiver() : Collections.emptyList();
            
            // Calcul direct du score avec TON PokerEvaluator
            int roundScore = PokerEvaluator.calculateFinalWeight(p.getHand(), riverToUse);
            scores.add(new PlayerScore(p, roundScore));

            // On enregistre le bonus pour la manche suivante
            PokerEvaluator.HandType bestHand = PokerEvaluator.detectBestHand(p.getHand(), riverToUse);
            p.setNextRoundBonus(bestHand);

            // NOUVEAU : On sauvegarde le score indépendant de cette manche
            p.setLastRoundScore(roundScore);
            
            // Et on l'additionne au score global (effet boule de neige)
            p.addGamePoints(roundScore);
        }

        // On trie pour savoir qui a le plus petit score sur CETTE manche
        scores.sort((a, b) -> {
            if (a.score != b.score) return Integer.compare(a.score, b.score);
            return PokerEvaluator.compareEqualScores(a.player.getHand(), b.player.getHand()) == 1 ? -1 : 1;
        });
        Player winner = scores.get(0).player;

        // Pénalité Deutsch si le lanceur n'est pas le vainqueur (rajoute 10 au score)
        if(deutschCaller != null && !deutschCaller.equals(winner)) {
            System.out.println("DEUTSCH raté ! " + deutschCaller.getName() + " Penalité +10 points");
            deutschCaller.setLastRoundScore(deutschCaller.getLastRoundScore() + 10);
            deutschCaller.addGamePoints(10); 
        }

        if (gameEventListener != null) {
            List<Player> rankedPlayers = scores.stream().map(PlayerScore::player).toList();
            gameEventListener.onRoundEnded(rankedPlayers);
        }
    }

    public void endGame() {
        if (players.isEmpty()) return;
        Player winner = players.stream()
                .min((p1, p2) -> Integer.compare(p1.getTotalGamePoints(), p2.getTotalGamePoints()))
                .orElse(players.get(0));

        System.out.println("LA PARTIE EST FINIE ! Le grand gagnant est : " + winner.getName());
        if (gameEventListener != null) {
            gameEventListener.onGameEnded(winner);
        }
        // Rajouter une vue de fin de partie avec les scores et un bouton pour recommencer une partie (à faire)
        // Pour éviter que un round se relance après le round 4, on peut soit afficher un écran de fin de partie, soit proposer de recommencer une partie (à faire)
    }

    public void concludePowerVision() {
        finalizePower();
        nextTurn();
    }
}