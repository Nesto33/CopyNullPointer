package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.model.Card;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

public class CardView2 extends StackPane {
    private final Card card;
    private final ImageView imageView;
    private boolean isRevealed;


    private static final String BACK_IMAGE_PATH = "/images/cards/back.png";

    public CardView2(Card card, boolean initiallyRevealed) {
        this.card = card;
        this.isRevealed = initiallyRevealed;
        this.imageView = new ImageView();

        // Taille standard d'une carte
        this.imageView.setFitWidth(100);
        this.imageView.setPreserveRatio(true);

        this.getChildren().add(imageView);
        updateVisual();
    }

    public void setRevealed(boolean revealed) {
        this.isRevealed = revealed;
        updateVisual();
    }

    public void updateVisual() {
        String imagePath;
        if (isRevealed) {
            imagePath = "/images/cards/" + card.getSuit() + "/" + card.getRank() + " of " + card.getSuit() + ".png";
        } else {
            imagePath = BACK_IMAGE_PATH;
        }


        try {
            Image img = new Image(getClass().getResourceAsStream(imagePath));
            imageView.setImage(img);
        } catch (Exception e) {
            System.out.println("Erreur chargement image : " + imagePath);
        }
    }

    public Card getCard() {
        return card;
    }

    public void setCardSize(double width) {
        this.imageView.setFitWidth(width);
        this.imageView.setPreserveRatio(true);
    }
}