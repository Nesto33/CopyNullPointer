package fr.univ.riverdeutsch.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PlayerTest {

    private Player player;
    private Card card1;
    private Card card2;

    @BeforeEach
    void setUp() {
        player = new Player("Test Player");
        card1 = new Card(1, Card.COEUR);
        card2 = new Card(2, Card.PIQUE);
    }

    @Test
    void testPlayerCreation() {
        assertEquals("Test Player", player.getName());
        assertTrue(player.getHand().isEmpty());
        assertEquals(0, player.getHandSize());
        assertFalse(player.hasCalledDeutsch());
    }

    @Test
    void testAddCard() {
        player.addCard(card1);
        assertEquals(1, player.getHandSize());
        assertTrue(player.getHand().contains(card1));
    }

    @Test
    void testAddNullCard() {
        player.addCard(null);
        assertEquals(0, player.getHandSize());
    }

    @Test
    void testCallDeutsch() {
        assertFalse(player.hasCalledDeutsch());
        player.callDeutsch();
        assertTrue(player.hasCalledDeutsch());
    }

    @Test
    void testSwapCard() {
        player.addCard(card1);
        Card oldCard = player.swapCard(0, card2);
        assertEquals(card1, oldCard);
        assertEquals(card2, player.getHand().get(0));
        assertEquals(1, player.getHandSize());
    }

    @Test
    void testSwapCardInvalidIndex() {
        player.addCard(card1);
        Card returnedCard = player.swapCard(1, card2);
        assertNull(returnedCard);
        assertEquals(card1, player.getHand().get(0));
        assertEquals(1, player.getHandSize());

        returnedCard = player.swapCard(-1, card2);
        assertNull(returnedCard);
    }

    @Test
    void testToString() {
        assertEquals("Joueur Test Player (0 cartes)", player.toString());
        player.addCard(card1);
        assertEquals("Joueur Test Player (1 cartes)", player.toString());
    }
}