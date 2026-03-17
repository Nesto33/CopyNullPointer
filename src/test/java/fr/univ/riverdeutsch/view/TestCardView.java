package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.model.Card;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.scene.paint.Color;

import java.net.URL;

public class TestCardView extends Application {

    @Override
    public void start(Stage primaryStage) {
        System.out.println("=== DÉBUT DU TEST DE CHARGEMENT DES IMAGES ===");

        // 1. Création de cartes de test
        // Assure-toi que Card.COEUR et Card.PIQUE retournent bien des String comme "HEARTS" ou "COEUR"
        Card card1 = new Card(13, Card.COEUR);
        Card card2 = new Card(7, Card.PIQUE);

        // 2. Vérification manuelle des chemins dans la console avant de lancer l'UI
        checkPath("/images/cards/back.png");
        checkPath("/images/cards/" + card1.getRank() + " of " + card1.getSuit() + ".png");

        // 3. Création des vues
        CardView2 view1 = new CardView2(card1, true);  // Forcer révélée
        CardView2 view2 = new CardView2(card2, false); // Face cachée

        // 4. Mise en page
        HBox cardsBox = new HBox(20, view1, view2);
        cardsBox.setAlignment(Pos.CENTER);

        Label infoLabel = new Label("Si les cartes sont blanches, vérifiez la console (System.out)");
        infoLabel.setTextFill(Color.WHITE);

        VBox root = new VBox(20, cardsBox, infoLabel);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #2c3e50; -fx-padding: 50;");

        Scene scene = new Scene(root, 500, 400);
        primaryStage.setTitle("River Deutsch - Image Tester");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // Petite méthode utilitaire pour tester si le fichier existe pour Java
    private void checkPath(String path) {
        URL res = getClass().getResource(path);
        if (res == null) {
            System.err.println("❌ ÉCHEC : Fichier introuvable -> " + path);
            System.err.println("   Note : Vérifiez que le dossier est dans src/main/resources" + path);
        } else {
            System.out.println("✅ TROUVÉ : " + path);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}