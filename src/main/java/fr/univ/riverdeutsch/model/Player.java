package fr.univ.riverdeutsch.model;

import fr.univ.riverdeutsch.logic.PokerEvaluator;

import java.util.ArrayList;
import java.util.List;

public class Player {
    private final String name;
    private final List<Card> hand;
    private boolean hasCalledDeutsch;
    private PokerEvaluator.HandType nextRoundBonus = PokerEvaluator.HandType.NONE;

    private boolean isProtected = false;
    private int totalGamePoints = 0;


    public Player(String name){
        this.name = name;
        this.hand = new ArrayList<>();
        this.hasCalledDeutsch = false;
    }

    public String getName(){
        return this.name;
    }

    public List<Card> getHand(){
        return this.hand;
    }

    public int getHandSize(){
        return getHand().size();
    }

    public int getTotalGamePoints() {
        return totalGamePoints;
    }

    public boolean getisProtected() { return isProtected; }

    public void addGamePoints(int points) {
        this.totalGamePoints += points;
    }

    public void callDeutsch() {
        this.hasCalledDeutsch = true;
    }

    public boolean hasCalledDeutsch() {
        return hasCalledDeutsch;
    }

    public void resetDeutsch() { this.hasCalledDeutsch = false; }

    public void addCard(Card card) {
        if (card != null) {
            this.hand.add(card);
        }
    }

    public void setProtected(boolean isProtected) { this.isProtected = isProtected; }

    //Swap avec une des cartes quand on pioche
    public Card swapCard(int index, Card newCard){
        if(index >= 0 && index < hand.size()){
            Card oldCard = hand.get(index);
            hand.set(index, newCard);
            return oldCard;
        }
        return null;
    }

    public void setNextRoundBonus(PokerEvaluator.HandType bonus) {
        this.nextRoundBonus = bonus;
    }

    public PokerEvaluator.HandType getNextRoundBonus(){
        return this.nextRoundBonus;
    }



    @Override
    public String toString() {
        return "Joueur " + name + " (" + hand.size() + " cartes)";
    }

}
