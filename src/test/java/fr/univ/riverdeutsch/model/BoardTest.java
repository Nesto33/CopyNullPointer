package fr.univ.riverdeutsch.model;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


public class BoardTest {

    private Board board;



    @BeforeEach
    void setUp() {
        board = new Board();

    }

    @Test
    void testBoardInitialization() {
        assertNotNull(board);
        assertNotNull(board.getRiver());
        assertNotNull(board.getDiscardPile());
        assertEquals(1, board.getDiscardPile().size());
        assertEquals(2, board.getRiver().size());
        assertEquals(49, board.getDeckSize()); // 52 cards minus 2 in river and 1 in discard
    }



    @Test
    void testDrawFromDeck() {
        int initialDeckSize = board.getDeckSize(); // 52 cards minus 2 in river and 1 in discard --> 49
        assertFalse(board.isDeckEmpty());
        Card drawnCard = board.drawFromDeck();
        assertNotNull(drawnCard);
        assertEquals(initialDeckSize - 1, board.getDeckSize(), "La taille du deck doit diminuer de 1 après la pioche."); // 1 card drawn
    }

    @Test
    void testAddToDiscard() {
        Card card = new Card(10, Card.COEUR);
        int initialDiscardSize = board.getDiscardPile().size();
        board.addToDiscard(card);
        assertEquals(initialDiscardSize + 1, board.getDiscardPile().size());
        assertEquals(card, board.getDiscardPile().peek());
    }

    @Test
    void testFaceUpRiverCards() {
        for (Card card : board.getRiver()) {
            assertFalse(card.isFaceUp(), "River cards shouldn't be face up.");
        }


    }

    @Test
    void testFaceUpDiscardCard() {
        assertTrue(board.getDiscardPile().peek().isFaceUp(), "Discard pile's top card should be face up.");
        Card card = new Card(10, Card.COEUR);
        board.addToDiscard(card);
        assertTrue(board.getDiscardPile().peek().isFaceUp(), "Newly added discard card should be face up.");
    }



}
