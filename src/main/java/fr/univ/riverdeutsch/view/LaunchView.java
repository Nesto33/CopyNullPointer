package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.network.GameClient;
import fr.univ.riverdeutsch.network.GameMessage;
import fr.univ.riverdeutsch.controller.GameManager;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.Glow;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import java.util.Random;

public class LaunchView extends StackPane {

    private final Random random = new Random();

    private Label titleCyan;
    private Label titleMagenta;
    private Label titleWhite;
    private GameClient gameClient; 
    private String lastUserEntered = "Anonymous"; // Pour stocker le pseudo

    public LaunchView(Runnable onPlayAction) {
        Font font = Font.loadFont(getClass().getResourceAsStream("/fonts/Metal_Slug.ttf"), 10);
        this.getStylesheets().add(getClass().getResource("/css/null-pointer.css").toExternalForm());
        this.getStylesheets().add(getClass().getResource("/css/login-panel.css").toExternalForm());

        this.getStyleClass().add("menu-background");

        StackPane gridLayer = new StackPane();
        gridLayer.getStyleClass().add("retro-grid");

        VBox contentBox = new VBox(40);
        contentBox.setAlignment(Pos.CENTER);

        StackPane logoStack = createGlitchLogo("NULL POINTER");

        // Utilisation du LoginPane
        LoginPane loginPane = new LoginPane(
                (user, host, port) -> {
                    this.lastUserEntered = user; // On mémorise le pseudo ici
                    System.out.println("Tentative de connexion : " + user);
                    try {
                        int portInt = Integer.parseInt(port);
                        
                        gameClient = new GameClient(host, portInt, message -> {
                            Platform.runLater(() -> handleNetworkMessage(message));
                        });

                        gameClient.connect();
                        
                        // Note: On ne fait plus le CONNECT ici, on le fera au clic sur le LOBBY dans Main.java
                        
                        onPlayAction.run();
                        
                    } catch (NumberFormatException e) {
                        System.err.println("Port invalide");
                    }
                },
                () -> {
                    System.out.println("Redirection vers inscription");
                }
        );

        Button playBtn = createGlitchButton("EXECUTE");
        playBtn.setOnAction(e -> onPlayAction.run());

        Button quitBtn = createGlitchButton("SYSTEM_SHUTDOWN");
        quitBtn.setOnAction(e -> System.exit(0));

        contentBox.getChildren().addAll(logoStack, loginPane, playBtn, quitBtn);

        StaticNoiseEffect noiseLayer = new StaticNoiseEffect(this.getWidth(), this.getHeight());
        noiseLayer.widthProperty().bind(this.widthProperty());
        noiseLayer.heightProperty().bind(this.heightProperty());

        StackPane scanlineLayer = new StackPane();
        scanlineLayer.getStyleClass().add("scanlines");
        scanlineLayer.setMouseTransparent(true); 

        this.getChildren().addAll(gridLayer, contentBox, noiseLayer, scanlineLayer);

        startGlitchAnimation();
    }

    // --- MÉTHODES AJOUTÉES POUR RÉPARER LE MAIN.JAVA ---

    /**
     * Permet au Main de récupérer la connexion établie
     */
    public GameClient getGameClient() {
        return this.gameClient;
    }

    /**
     * Permet au Main de récupérer le pseudo utilisé lors du login
     */
    public String getPlayerName() {
        return this.lastUserEntered;
    }

    // --- RESTE DU CODE (SANS CHANGEMENT) ---

    private void handleNetworkMessage(GameMessage message) {
        System.out.println("Signal reçu du serveur : " + message.getAction());
    }

    private StackPane createGlitchLogo(String text) {
        StackPane stack = new StackPane();
        titleCyan = new Label(text);
        titleCyan.getStyleClass().add("glitch-text");
        titleCyan.setTextFill(Color.CYAN);
        titleCyan.setOpacity(0.7);

        titleMagenta = new Label(text);
        titleMagenta.getStyleClass().add("glitch-text");
        titleMagenta.setTextFill(Color.MAGENTA);
        titleMagenta.setOpacity(0.7);

        titleWhite = new Label(text);
        titleWhite.getStyleClass().add("glitch-text");
        titleWhite.setTextFill(Color.WHITE);

        Glow glow = new Glow(0.8);
        titleWhite.setEffect(glow);

        stack.getChildren().addAll(titleCyan, titleMagenta, titleWhite);
        return stack;
    }

    private Button createGlitchButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("menu-btn");
        return btn;
    }

    private void startGlitchAnimation() {
        new AnimationTimer() {
            private long lastUpdate = 0;
            @Override
            public void handle(long now) {
                if (now - lastUpdate >= 50_000_000) {
                    glitchEffect();
                    lastUpdate = now;
                }
            }
        }.start();
    }

    private void glitchEffect() {
        if (random.nextDouble() > 0.90) {
            double shiftX = random.nextInt(10) - 5;
            double shiftY = random.nextInt(5) - 2;
            titleCyan.setTranslateX(-shiftX * 2);
            titleMagenta.setTranslateX(shiftX * 2);
            titleWhite.setTranslateY(shiftY);
            titleWhite.setVisible(random.nextBoolean());
        } else {
            titleCyan.setTranslateX(-2);
            titleMagenta.setTranslateX(2);
            titleWhite.setTranslateY(0);
            titleWhite.setVisible(true);
        }
    }
}