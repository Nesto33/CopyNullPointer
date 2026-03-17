package fr.univ.riverdeutsch;

import fr.univ.riverdeutsch.network.GameClient;
import fr.univ.riverdeutsch.network.GameMessage;
import fr.univ.riverdeutsch.view.LaunchView;
import fr.univ.riverdeutsch.view.MenuView;
import fr.univ.riverdeutsch.view.GameView;
import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Player;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.scene.Scene;

public class Main extends Application {
    private GameClient gameClient; // Stockage de la connexion active

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("NULL POINTER");

        // On initialise une scène vide au départ
        Scene scene = new Scene(new javafx.scene.layout.Region(), 1280, 720);

        // On crée la vue de lancement (Login)
        LaunchView launchView = new LaunchView(() -> {
            
            // RÉSEAU : On récupère l'instance du client créée lors du Login
            this.gameClient = ((LaunchView)scene.getRoot()).getGameClient();
            String playerName = ((LaunchView)scene.getRoot()).getPlayerName();

            // ÉCOUTEUR RÉSEAU : Si le serveur envoie le plateau, on change de vue
            if (gameClient != null) {
                gameClient.setMessageHandler(message -> {
                    if ("UPDATE_BOARD".equals(message.getAction()) || "GAME_STARTED".equals(message.getAction())) {
                        Platform.runLater(() -> {
                            GameManager manager = (GameManager) message.getPayload();
                            Player local = null;
                            for (Player p : manager.getPlayers()) {
                                if (p.getName().equals(playerName)) {
                                    local = p;
                                    break;
                                }
                            }
                            if (local != null) {
                                GameView gameTable = new GameView(manager, local, gameClient);
                                scene.setRoot(gameTable);
                            }
                        });
                    }
                });
            }

            // Création du MenuView avec le 5ème paramètre pour démarrer le match
            MenuView menuView = new MenuView(
                () -> System.out.println("Action Options..."),
                () -> System.out.println("Action Rules..."),
                () -> System.out.println("Action Profile..."),
                () -> {
                    // ACTION DU LOBBY : On envoie enfin le signal au serveur
                    if (gameClient != null) {
                        System.out.println("[RÉSEAU] Envoi du signal CONNECT pour " + playerName);
                        gameClient.send(new GameMessage("CONNECT", playerName));
                    }
                },
                () -> {
                    // NOUVELLE ACTION : Bouton "Démarrer la partie"
                    if (gameClient != null) {
                        System.out.println("[RÉSEAU] Demande de démarrage du match !");
                        gameClient.send(new GameMessage("START_MATCH", playerName));
                    }
                }
            );
            scene.setRoot(menuView);
        });

        scene.setRoot(launchView);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}