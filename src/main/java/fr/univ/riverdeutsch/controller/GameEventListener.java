package fr.univ.riverdeutsch.controller;

import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;
import java.util.List;
import java.util.Map;

public interface GameEventListener {
    // Appelé quand le tour change
    void onTurnChanged(Player newPlayer);

    // Appelé au début d'une manche pour montrer les cartes (Peek initial)
    void onRoundStarted(int roundNumber, Map<Player, List<Card>> cardsToReveal);

    // Appelé à la fin d'une manche (Score intermédiaire)
    void onRoundEnded(List<Player> rankedPlayers);

    // Appelé quand la partie est totalement finie
    void onGameEnded(Player winner);

    void onGameMessage(String message, String type);

    void onPowerExecuted(Card card, Player source, Player target);
    void onCardsRevealed(List<Card> cards);

    void onBackToMenu();
}