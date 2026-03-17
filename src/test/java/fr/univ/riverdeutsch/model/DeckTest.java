package fr.univ.riverdeutsch.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    private Deck deck;

    @BeforeEach
    void setUp() {
        deck = new Deck();
    }

    @Test
    void testDeckInitialization() {
        assertEquals(52, deck.size());
    }

    @Test
    void testShuffle() {
        Deck deckToShuffle = new Deck();
        List<Card> originalOrder = new ArrayList<>();
        for (int i = 0; i < 52; i++) {
            originalOrder.add(deckToShuffle.draw());
        }

        // Reset and shuffle
        deckToShuffle = new Deck();
        deckToShuffle.shuffle();
        List<Card> shuffledOrder = new ArrayList<>();
        for (int i = 0; i < 52; i++) {
            shuffledOrder.add(deckToShuffle.draw());
        }

        assertNotEquals(originalOrder, shuffledOrder, "Shuffling should change the order of cards.");
        assertEquals(52, shuffledOrder.size());
    }

    @Test
    void testDraw() {
        Card firstCard = deck.draw();
        assertNotNull(firstCard);
        assertEquals(51, deck.size());

        Card secondCard = deck.draw();
        assertNotNull(secondCard);
        assertEquals(50, deck.size());

        assertNotEquals(firstCard, secondCard);
    }

    @Test
    void testDrawUntilEmpty() {
        for (int i = 0; i < 52; i++) {
            assertNotNull(deck.draw());
        }
        assertEquals(0, deck.size());
        assertNull(deck.draw(), "Drawing from an empty deck should return null.");
    }
}