package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Player;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class GameLauncher extends Application {
    @Override
    public void start(Stage primaryStage) {
        // 1. Setup du moteur de jeu
        GameManager gm = new GameManager();
        Player p1 = new Player("Thomas");
        Player p2 = new Player("Player 2");
        Player p3 = new Player("Player 3");
        Player p4 = new Player("Player 4");
        gm.addPlayer(p1);
        gm.addPlayer(p2);
        gm.addPlayer(p3);
        gm.addPlayer(p4);
        GameView gameView = new GameView(gm, p1);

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