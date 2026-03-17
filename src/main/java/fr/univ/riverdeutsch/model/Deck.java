package fr.univ.riverdeutsch.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck implements Serializable {
    private static final long serialVersionUID = 1L;
    private final List<Card> cards;


    public Deck() {
        this.cards = new ArrayList<>();
        initializeDeck();
    }


    private void initializeDeck() {
        String[] suits = {Card.COEUR, Card.PIQUE, Card.CARREAU, Card.TREFLE};

        for (String suit : suits) {
            for (int rank = 1; rank <= 13; rank++) {
                cards.add(new Card(rank, suit));
            }
        }
    }

    public void shuffle() {
        Collections.shuffle(this.cards);
    }

    public Card draw() {
        if (cards.isEmpty()) {
            return null;
        }
        return cards.removeFirst();
    }

    public int size() {
        return cards.size();
    }

    public void addCard(Card card) {
        if (card != null) {
            this.cards.add(card);
        }
    }

}
