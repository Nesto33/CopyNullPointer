package fr.univ.riverdeutsch.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CardTest {

    @Test
    void testCardCreation() {
        Card card = new Card(1, Card.PIQUE);
        assertEquals(1, card.getRank());
        assertEquals(Card.PIQUE, card.getSuit());
        assertFalse(card.isFaceUp());
    }

    @Test
    void testIsRedAndIsBlack() {
        Card redCard = new Card(10, Card.COEUR);
        Card blackCard = new Card(10, Card.TREFLE);
        assertTrue(redCard.isRed());
        assertFalse(redCard.isBlack());
        assertTrue(blackCard.isBlack());
        assertFalse(blackCard.isRed());
    }

    @Test
    void testGetCardValue() {
        Card seven = new Card(7, Card.CARREAU);
        assertEquals(7, seven.getCardValue());

        Card jack = new Card(11, Card.PIQUE);
        assertEquals(10, jack.getCardValue());

        Card redKing = new Card(13, Card.COEUR);
        assertEquals(0, redKing.getCardValue());

        Card blackKing = new Card(13, Card.PIQUE);
        assertEquals(25, blackKing.getCardValue());
    }

    @Test
    void testGetPower() {
        Card ace = new Card(1, Card.PIQUE);
        assertEquals(Card.Power.ATTACK, ace.getPower());

        Card seven = new Card(7, Card.TREFLE);
        assertEquals(Card.Power.PEEK_RIVER, seven.getPower());

        Card ten = new Card(10, Card.COEUR);
        assertEquals(Card.Power.PEEK_OPPONENT, ten.getPower());

        Card jack = new Card(11, Card.CARREAU);
        assertEquals(Card.Power.SWAP, jack.getPower());

        Card queen = new Card(12, Card.PIQUE);
        assertEquals(Card.Power.PEEK, queen.getPower());

        Card five = new Card(5, Card.TREFLE);
        assertEquals(Card.Power.NONE, five.getPower());
    }

    @Test
    void testToString() {
        Card queenOfHearts = new Card(12, Card.COEUR);
        assertEquals("Queen of Heart", queenOfHearts.toString());

        Card aceOfSpades = new Card(1, Card.PIQUE);
        assertEquals("Ace of Club", aceOfSpades.toString());
    }
}
