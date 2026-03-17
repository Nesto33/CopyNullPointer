package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.model.Card;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ImageGalleryTest extends Application {

    @Override
    public void start(Stage primaryStage) {
        // 1. Conteneur principal (FlowPane permet de passer à la ligne automatiquement)
        FlowPane gallery = new FlowPane(15, 15);
        gallery.setPadding(new Insets(20));
        gallery.setAlignment(Pos.CENTER);
        gallery.setStyle("-fx-background-color: #1e272e;"); // Fond sombre

        // 2. Création d'un échantillon de cartes à tester
        // Assure-toi que Card.COEUR, etc., correspondent aux noms de tes fichiers
        Card[] testCards = {
                new Card(1, Card.COEUR),   // As de Coeur
                new Card(13, Card.PIQUE),  // Roi de Pique
                new Card(10, Card.CARREAU),// 10 de Carreau
                new Card(7, Card.TREFLE)   // 7 de Trèfle
        };

        // 3. Ajout des CardView à la galerie
        for (Card c : testCards) {
            VBox cardContainer = new VBox(5);
            cardContainer.setAlignment(Pos.CENTER);

            // On crée la vue et on force l'affichage (FaceUp)
            CardView2 cv = new CardView2(c, true );
            cv.setRevealed(true);

            Label label = new Label(c.getRank() + " of " + c.getSuit());
            label.setStyle("-fx-text-fill: white; -fx-font-size: 10px;");

            cardContainer.getChildren().addAll(cv, label);
            gallery.getChildren().add(cardContainer);
        }

        // 4. Ajout d'une carte face cachée (le dos)
        CardView2 backView = new CardView2(null, false);
        backView.setRevealed(false);
        VBox backContainer = new VBox(5, backView, new Label("Back Card"));
        gallery.getChildren().add(backContainer);

        // 5. Affichage
        Scene scene = new Scene(gallery, 600, 400);
        primaryStage.setTitle("River Deutsch - Galerie de Test Images");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}