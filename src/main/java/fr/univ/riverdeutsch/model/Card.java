package fr.univ.riverdeutsch.model;

import java.io.Serializable;
import java.util.Objects;

public class Card implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int rank;
    private final String suit;
    private boolean isFaceUp;

    public enum Power {
        NONE,           // Pas de pouvoir (2, 3, 4, 5, 6)
        PEEK_RIVER,     // 7, 8 : Voir Rivière
        PEEK_OPPONENT,  // 9, 10 : Voir Adversaire
        SWAP,           // Valet : Échanger
        PEEK,           // Dame : Voir son jeu
        ATTACK          // As : Attaque
    }

    public static final String COEUR = "Heart";
    public static final String CARREAU = "Square";
    public static final String PIQUE = "Club";
    public static final String TREFLE = "Clover";

    public Card(int rank, String suit){
        this.rank = rank;
        this.suit = suit;
        this.isFaceUp = false;
    }

    public int getRank(){
        return this.rank;
    }
    public String getSuit(){
        return this.suit;
    }

    public boolean isRed(){
        return (this.suit.equals("Heart") || this.suit.equals("Square"));
    }
    public boolean isBlack(){
        return (this.suit.equals("Club") || this.suit.equals("Clover"));
    }

    public boolean isFaceCard() {
        return rank >= 11; 
    }
    public boolean isFaceUp() { return isFaceUp;}

    public int getCardValue() {
        if (getRank() == 13) {
            if (isRed()) {
                return 0;
            }else{
                return 25;
            }
        }
        if (isFaceCard())
            return 10;

        return this.rank;
    }

    public void flip() {
        isFaceUp = !isFaceUp;
    }

    public void setFaceUp(boolean faceUp) {
        isFaceUp = faceUp;
    }

    // Potentiellement à supprimer
    public Card getRandomCard(){
        int randomRank = (int) ((Math.random() *13)+1);
        String[] suits = {"Heart", "Square", "Club", "Clover"};
        String randomSuit = suits[(int) (Math.random() * 4)];
        return new Card( randomRank, randomSuit );
    }

    public Power getPower(){
        if(rank == 1) return Power.ATTACK;
        if (rank == 7 || rank == 8) return Power.PEEK_RIVER;
        if (rank == 9 || rank == 10) return Power.PEEK_OPPONENT;
        if (rank == 11) return Power.SWAP;
        if (rank == 12) return Power.PEEK;
        else return Power.NONE;
    }

    @Override
    public String toString(){
        String valueStr;
        if (rank ==1) valueStr = "Ace";
        else if (rank ==11) valueStr = "Jack";
        else if (rank ==12) valueStr = "Queen";
        else if (rank ==13) valueStr = "King";
        else valueStr = String.valueOf(rank);

        return valueStr + " of " + suit;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Card card = (Card) o;
        return rank == card.rank && suit.equals(card.suit);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rank, suit);
    }
}