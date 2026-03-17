package fr.univ.riverdeutsch.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Stack;

public class Board implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Deck deck;
    private final List<Card> river;
    private final Stack<Card> discardPile;

    public Board(){
        this.deck = new Deck();
        this.deck.shuffle();

        this.river = new ArrayList<>();
        this.discardPile = new Stack<>();


    }

    public void initializeBoard(){
        river.clear();

        //rivière ici
        if(deck.size()>= 2){
            river.add(deck.draw());
            river.add(deck.draw());
        }

        //défausse ici
        if (deck.size() > 0) {
            Card firstDiscard = deck.draw();
            firstDiscard.setFaceUp(true); // On la retourne IMMÉDIATEMENT
            discardPile.push(firstDiscard);
        }

    }

    public Card drawFromDeck() {
        if (this.deck.size() == 0) {
            reshuffleDiscardIntoDeck();
        }

        Card drawn = deck.draw();
        if (drawn == null) {
            System.out.println("ERREUR CRITIQUE : Plus aucune carte dans le deck ET la défausse.");
        }
        return drawn;
    }

    public void addToDiscard(Card card){
        card.setFaceUp(true);
        discardPile.push(card);
    }

    public List<Card> getRiver(){
        return river;
    }


    //a supprimer
    public Card peekRiverCard(int index) {
        if (index >= 0 && index < river.size()) {
            return river.get(index);
        }
        return null;
    }

    public boolean isDeckEmpty(){
        return deck.size() == 0;
    }


    public Stack<Card> getDiscardPile() {
        return discardPile;
    }

    public int getDeckSize() {
        return deck.size();
    }


    public void reshuffleDiscardIntoDeck() {
        // S'il n'y a qu'une carte ou moins, on ne peut pas recycler
        if (discardPile.size() <= 1) {
            System.out.println("Défausse trop courte pour être recyclée.");
            return;
        }

        System.out.println("Système : Recyclage de la défausse (conservation de la carte active)...");

        // on garde la carte du dessus
        Card activeCard = discardPile.pop();

        // on vide dans le deck
        while (!discardPile.isEmpty()) {
            Card c = discardPile.pop();
            c.setFaceUp(false); // On cache pour la nouvelle pioche
            this.deck.addCard(c);
        }

        //mélanger
        this.deck.shuffle();

        // remettre la carte active sur la défausse
        discardPile.push(activeCard);

        System.out.println("Deck reconstitué. Carte active : " + activeCard);
    }


    }






