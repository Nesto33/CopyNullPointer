package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Player;
import fr.univ.riverdeutsch.network.GameClient;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class GameLauncher extends Application {

    // Ajout pour stocker la connexion réseau ngrok
    private static GameClient sharedClient;

    public static void setSharedClient(GameClient client) {
        sharedClient = client;
    }

    @Override
    public void start(Stage primaryStage) {
        // 1. Setup du moteur de jeu
        GameManager gm = new GameManager();
        Player p1 = new Player("Thomas");
        
        gm.addPlayer(p1);

        // Modification : injection du client réseau dans la vue
        GameView gameView = new GameView(gm, p1, sharedClient);

        gm.startNewGame();

        Scene scene = new Scene(gameView);
        primaryStage.setMaximized(true);
        primaryStage.setTitle("River Deutsch - Version Alpha");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}