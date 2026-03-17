package fr.univ.riverdeutsch.logic;

import fr.univ.riverdeutsch.model.Board;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;


public class PowerEngine implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 7-8 : Voir une carte de la Rivière */
    public List<Card> applyPeekRiverPower(Board board, int riverIndex) {
        if (riverIndex < 0 || riverIndex >= board.getRiver().size()) {
            System.out.println("Index rivière invalide.");
            return Collections.emptyList();
        }
        return List.of(board.getRiver().get(riverIndex));
    }

    /** 9-10 : Voir une carte d'un adversaire
     * (peut aussi servir à regarder son propre jeu avec la dame --> apprl de la méthode) */
    public List<Card> applyPeekOpponentPower(List<Player> players, int targetPlayerIndex, int targetCardIndex) {
        if (targetPlayerIndex < 0 || targetPlayerIndex >= players.size()) return Collections.emptyList();

        Player target = players.get(targetPlayerIndex);
        if (target == null || targetCardIndex < 0 || targetCardIndex >= target.getHandSize()) {
            return Collections.emptyList();
        }
        return List.of(target.getHand().get(targetCardIndex));
    }

    /** Dame : Voir une carte */
    public List<Card> applyPeekPower(List<Player> players, Board board, Integer targetPlayerIndex, Integer targetCardIndex, Integer riverIndex) {
        if (riverIndex != null){
            return applyPeekRiverPower(board, riverIndex);
        }
        //ici si le l'index du target c'est le currentplayer alors on regarde sa main sinon on regarde la main d'un adversaire
        if (targetPlayerIndex != null && targetCardIndex != null){
            return applyPeekOpponentPower(players, targetPlayerIndex, targetCardIndex);
        }

        return Collections.emptyList();
    }

    /** Valet : Échange de cartes (Swap) */
    public void applySwapPower(Player currentPlayer, List<Player> players, int myCardIndex, int targetPlayerIndex, int targetCardIndex) {
        if (currentPlayer == null || myCardIndex < 0 || myCardIndex >= currentPlayer.getHandSize()) return;
        if (targetPlayerIndex < 0 || targetPlayerIndex >= players.size()) return;

        Player target = players.get(targetPlayerIndex);
        if (target == null || target.getHand().isEmpty() || targetCardIndex < 0 || targetCardIndex >= target.getHandSize()) {
            return;
        }

        Card myCard = currentPlayer.getHand().get(myCardIndex);
        Card oppCard = target.getHand().get(targetCardIndex);

        currentPlayer.getHand().set(myCardIndex, oppCard);
        target.getHand().set(targetCardIndex, myCard);

        System.out.println("SWAP effectué entre " + currentPlayer.getName() + " et " + target.getName());
    }

    /** As : Attaque (piocher une carte et la donner à un adversaire) */
    public List<Card> applyAttackPower(Board board, List<Player> players, int targetPlayerIndex) {
        if (targetPlayerIndex < 0 || targetPlayerIndex >= players.size()) return Collections.emptyList();

        Player target = players.get(targetPlayerIndex);
        if (target == null) return Collections.emptyList();

        if (target.getisProtected()) {
            System.out.println("🛡️ BOUCLIER ACTIVÉ ! L'attaque contre " + target.getName() + " est bloquée.");
            target.setProtected(false); // Le bouclier est consommé
            return Collections.emptyList(); // On arrête ici, aucune carte n'est piochée
        }

        if (target.getNextRoundBonus() == PokerEvaluator.HandType.CARRE) {
            System.out.println("🛡️ GOD MODE ! " + target.getName() + " est immunisé contre tout.");
            return Collections.emptyList();
        }


        if (board.isDeckEmpty()) {
            board.reshuffleDiscardIntoDeck();
        }

        Card drawn = board.drawFromDeck();
        if (drawn != null) {
            drawn.setFaceUp(false);
            target.addCard(drawn);
            return List.of(drawn);
        }
        return Collections.emptyList();
    }

    /** Activation des pouvoirs */
    public List<Card> handlePower(Card card, Player currentPlayer, List<Player> players, Board board,
                                  Integer myCardIndex, Integer targetPlayerIndex,
                                  Integer targetCardIndex, Integer riverIndex) {

        if (card == null) return Collections.emptyList();



        Card.Power power = card.getPower();
        return switch (power) {
            case PEEK_RIVER -> applyPeekRiverPower(board, riverIndex);
            case PEEK_OPPONENT -> applyPeekOpponentPower(players, targetPlayerIndex, targetCardIndex);
            case PEEK -> applyPeekPower(players, board, targetPlayerIndex, targetCardIndex, riverIndex);
            case SWAP -> {
                applySwapPower(currentPlayer, players, myCardIndex, targetPlayerIndex, targetCardIndex);
                yield Collections.emptyList();
            }
            case ATTACK -> applyAttackPower(board, players, targetPlayerIndex);
            default -> Collections.emptyList();
        };
    }
}