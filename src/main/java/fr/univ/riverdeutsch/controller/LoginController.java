package fr.univ.riverdeutsch.controller;

import fr.univ.riverdeutsch.model.Player;
import fr.univ.riverdeutsch.network.GameClient;
import fr.univ.riverdeutsch.network.GameMessage;
import fr.univ.riverdeutsch.view.GameView;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField userField;
    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private Pane rootPane;

    private GameClient gameClient;

    @FXML
    public void handleLogin() {
        String pseudo = userField.getText();
        String host = hostField.getText();
        
        try {
            int port = Integer.parseInt(portField.getText());

            gameClient = new GameClient(host, port, message -> {
                Platform.runLater(() -> {
                    if ("UPDATE_BOARD".equals(message.getAction())) {
                        GameManager manager = (GameManager) message.getPayload();
                        
                        if (manager.getPlayers().size() >= 2) {
                            Player local = null;
                            for (Player p : manager.getPlayers()) {
                                if (p.getName().equals(pseudo)) {
                                    local = p;
                                    break;
                                }
                            }
                            
                            if (local != null) {
                                switchToGame(manager, local);
                            }
                        }
                    }
                });
            });

            gameClient.connect();
            gameClient.send(new GameMessage("CONNECT", pseudo));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void switchToGame(GameManager manager, Player localPlayer) {
        GameView gameView = new GameView(manager, localPlayer, gameClient);
        Stage stage = (Stage) rootPane.getScene().getWindow();
        Scene gameScene = new Scene(gameView, 1280, 720);
        stage.setScene(gameScene);
        stage.centerOnScreen();
    }

    @FXML
    public void handleExit() {
        System.exit(0);
    }
}