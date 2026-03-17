package fr.univ.riverdeutsch.logic;

import fr.univ.riverdeutsch.model.Board;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;

import java.io.Serializable;
import java.util.List;

public class RoundManager implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Nettoie le plateau et les mains des joueurs pour une nouvelle manche */
    public void resetForNewRound(Board board, List<Player> players) {
        // Défausser les mains des joueurs
        for (Player player : players) {
            for (Card card : player.getHand()) {
                board.addToDiscard(card);
            }
            player.getHand().clear();
            player.resetDeutsch();
        }

        // Défausser la rivière
        for (Card riverCard : board.getRiver()) {
            board.addToDiscard(riverCard);
        }
        board.getRiver().clear();

        // Remélanger tout
        board.reshuffleDiscardIntoDeck();
        board.getDiscardPile().clear();
    }

    /** Distribue les 4 cartes initiales à chaque joueur */
    public void distributeInitialCards(Board board, List<Player> players) {
        for (Player player : players) {
            for (int i = 0; i < 4; i++) {
                Card c = board.drawFromDeck();
                if (c != null) {
                    c.setFaceUp(false);
                    player.addCard(c);
                }
            }
        }
    }

    /** Gère l'attribution des bonus de poker à la fin d'une manche */
    public void evaluateAndAssignBonuses(List<Player> players, Board board) {
        for (Player player : players) {
            PokerEvaluator.HandType handType = PokerEvaluator.detectBestHand(player.getHand(), board.getRiver());
            player.setNextRoundBonus(handType);
            //la j'ai rajouter le pouvoir PROTECTED pour le bonus TWO_PAIRS
            if (handType == PokerEvaluator.HandType.TWO_PAIRS){
                player.setProtected (true);
            }else{
                player.setProtected(false);
            }
        }
    }

    /** Détermine combien de cartes un joueur peut voir au début selon son bonus */
    public int getPeekCount(Player player) {
        PokerEvaluator.HandType bonus = player.getNextRoundBonus();
        return switch (bonus) {
            case BRELAN -> 2;
            case FULL -> 3;
            default -> 1;
        };
    }

    /** Réinitialise les bonus de tous les joueurs */
    public void clearBonuses(List<Player> players) {
        for (Player p : players) {
            p.setNextRoundBonus(PokerEvaluator.HandType.NONE);
        }
    }

    /** Logique spécifique pour le bonus PAIR (voir la première carte de la rivière) */
    public Card getBonusRiverCard(Player player, Board board) {
        if (player.getNextRoundBonus() == PokerEvaluator.HandType.PAIR) {
            if (!board.getRiver().isEmpty()) {
                return board.getRiver().get(0);
            }
        }
        return null;
    }
}