package fr.univ.riverdeutsch.controller;
import fr.univ.riverdeutsch.model.Board;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


public class GameManagerTest {
    private GameManager gameManager;
    private Player player1;
    private Player player2;


    @BeforeEach
    void setUp() {
        player1 = new Player("Player 1");
        player2 = new Player("Player 2");
    }

    @Test
    void testAddPlayer() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        assertNotNull(gameManager.getPlayers());
        assertEquals(2, gameManager.getPlayers().size());
        assertEquals("Player 1", gameManager.getPlayers().get(0).getName());
        assertEquals("Player 2", gameManager.getPlayers().get(1).getName());
    }

    @Test
    void testStartNewGame() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.startNewGame();
        assertEquals(4, player1.getHandSize());
        assertEquals(4, player2.getHandSize());

        assertFalse(player1.getHand().isEmpty());
        assertFalse(player1.getHand().get(0).isFaceUp());

        assertFalse(player2.getHand().isEmpty());
        assertFalse(player2.getHand().get(0).isFaceUp());
    }

    @Test
    void testNextTurn() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.startNewGame();

        assertEquals("Player 1", gameManager.getCurrentPlayer().getName());
        gameManager.nextTurn();
        assertEquals("Player 2", gameManager.getCurrentPlayer().getName());
        gameManager.nextTurn();
        assertEquals("Player 1", gameManager.getCurrentPlayer().getName());
    }

    @Test
    void testAddNullPlayer() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(null);
        assertTrue(gameManager.getPlayers().isEmpty(), "Adding a null player should not change the players list.");
    }

    @Test
    void testAddMoreThanFourPlayers() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.addPlayer(new Player("Player 3"));
        gameManager.addPlayer(new Player("Player 4"));
        gameManager.addPlayer(new Player("Player 5")); // This should not be added

        assertEquals(4, gameManager.getPlayers().size(), "Should not allow more than 4 players.");
    }

    @Test
    void testGetCurrentPlayerWithNoPlayers() {
        GameManager gameManager = new GameManager();
        assertNull(gameManager.getCurrentPlayer(), "getCurrentPlayer should return null when there are no players.");
    }

    @Test
    void testNextTurnWithNoPlayers() {
        GameManager gameManager = new GameManager();
        assertDoesNotThrow(gameManager::nextTurn, "nextTurn should not throw an exception when there are no players.");
    }

    @Test
    void testStartNewGameWithNoPlayers() {
        GameManager gameManager = new GameManager();
        assertDoesNotThrow(gameManager::startNewGame, "startNewGame should not throw an exception when there are no players.");
    }


    //Ajout de tests face cachée et getInitialPeekCard

    @Test
    void testGetInitialPeekCard() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.startNewGame();
        List<Card> peekCard = gameManager.getInitialPeekCard(player1, 1);
        assertNotNull(peekCard, "getInitialPeekCard should return a card from the player's hand.");
        assertEquals(player1.getHand().get(0), peekCard.get(0), "getInitialPeekCard should return the first card in the player's hand.");
    }


    @Test
    void testApplyPeekRiverPower() {
        GameManager gameManager = new GameManager();
        Card cardWithPower = new Card(7, Card.PIQUE); // PEEK_RIVER
        int targetRiverIndex = 0;
        Card expectedCard = gameManager.getBoard().getRiver().get(targetRiverIndex);

        List<Card> returnedCards = gameManager.applyCardPower(cardWithPower, null, null, null, targetRiverIndex);
        assertEquals(1, returnedCards.size());
        assertEquals(expectedCard, returnedCards.get(0));
    }

    @Test
    void testApplyPeekOpponentPower() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.startNewGame();
        
        Player opponent = gameManager.getPlayers().get(1);
        Card cardWithPower = new Card(9, Card.PIQUE); // PEEK_OPPONENT
        
        List<Card> returnedCards = gameManager.applyCardPower(cardWithPower, null, 1, 0, null);

        assertEquals(1, returnedCards.size());
        assertEquals(opponent.getHand().get(0), returnedCards.get(0));
    }

    @Test
    void testApplyPeekSelfPower() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.startNewGame();
        Player currentPlayer = gameManager.getCurrentPlayer();
        Card cardWithPower = new Card(12, Card.PIQUE); // PEEK_SELF (Dame)

        List<Card> returnedCards = gameManager.applyCardPower(cardWithPower, null, null, 3, null);
        
        assertEquals(1, returnedCards.size());
        assertEquals(currentPlayer.getHand().get(3), returnedCards.get(0));
    }
    
    @Test
    void testApplySwapPower() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.startNewGame();

        Player currentPlayer = gameManager.getCurrentPlayer();
        Player opponent = gameManager.getPlayers().get(1);

        Card myCard = currentPlayer.getHand().get(0);
        Card opponentCard = opponent.getHand().get(0);

        Card cardWithPower = new Card(11, Card.PIQUE); // SWAP (Valet)

        gameManager.applyCardPower(cardWithPower, 0, 1, 0, null);

        assertEquals(opponentCard, currentPlayer.getHand().get(0));
        assertEquals(myCard, opponent.getHand().get(0));
    }

    @Test
    void testApplyAttackPower() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.addPlayer(player2);
        gameManager.startNewGame();

        Board board = gameManager.getBoard();
        int initialDeckSize = board.getDeckSize();
        Player opponent = gameManager.getPlayers().get(1);
        int initialOpponentHandSize = opponent.getHandSize();

        Card cardWithPower = new Card(1, Card.PIQUE); // ATTACK (As)
        
        gameManager.applyCardPower(cardWithPower, null, 1, null, null);
        
        assertEquals(initialDeckSize - 1, board.getDeckSize());
        assertEquals(initialOpponentHandSize + 1, opponent.getHandSize());
        assertFalse(opponent.getHand().get(initialOpponentHandSize).isFaceUp());
    }

    @Test
    void testApplyPowerNone() {
        GameManager gameManager = new GameManager();
        gameManager.addPlayer(player1);
        gameManager.startNewGame();
        Card cardWithNoPower = new Card(5, Card.COEUR); // No power
        
        List<Card> returnedCards = gameManager.applyCardPower(cardWithNoPower, null, null, null, null);
        
        assertTrue(returnedCards.isEmpty());
    }

}
