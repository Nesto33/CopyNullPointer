package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.controller.MusicManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.Cursor;

public class MenuView extends StackPane {

    // NOUVEAU : Ajout du 5ème paramètre "onStartMatchAction"
    public MenuView(Runnable onOptionsAction, Runnable onRulesAction, Runnable onProfileAction, Runnable onLobbyAction, Runnable onStartMatchAction) {

        MusicManager.playMusic();
        this.getStylesheets().add(getClass().getResource("/css/null-pointer.css").toExternalForm());
        this.getStyleClass().add("menu2-background");

        BorderPane mainLayout = new BorderPane();

        // Les boutons à gauche ici
        VBox leftButtons = new VBox(20);
        leftButtons.setAlignment(Pos.CENTER_LEFT);
        leftButtons.setPadding(new Insets(20));

        // NOUVEAU : Bouton pour démarrer manuellement
        Button startBtn = createMenuButton("DÉMARRER LA PARTIE");
        startBtn.setStyle("-fx-border-color: #2ecc71; -fx-text-fill: #2ecc71; -fx-font-size: 18px;"); // Bouton vert bien visible
        startBtn.setOnAction(e -> onStartMatchAction.run());

        Button optionsBtn = createMenuButton("OPTIONS");
        optionsBtn.setOnAction(e -> onOptionsAction.run());

        Button rulesBtn = createMenuButton("RULES");
        rulesBtn.setOnAction(e -> onRulesAction.run());
        
        Button quitBtn = createMenuButton("QUIT");
        quitBtn.setOnAction(e -> System.exit(0));

        leftButtons.getChildren().addAll(startBtn, optionsBtn, rulesBtn, quitBtn);
        mainLayout.setLeft(leftButtons);

        // Le button profil a modifié
        HBox topBox = new HBox();
        topBox.setAlignment(Pos.TOP_LEFT);
        topBox.setPadding(new Insets(10));

        Button profileBtn = createMenuButton("PROFIL");
        profileBtn.setOnAction(e -> onProfileAction.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button audioBtn = createMenuButton("AUDIO: ON");

        audioBtn.setOnAction(e -> {
            boolean isMuted = MusicManager.toggleMute();
            audioBtn.setText(isMuted ? "AUDIO: OFF" : "AUDIO: ON");

            if (isMuted) {
                audioBtn.getStyleClass().add("audio-off");
            } else {
                audioBtn.getStyleClass().remove("audio-off");
            }
        });

        topBox.getChildren().addAll(profileBtn, spacer, audioBtn);
        mainLayout.setTop(topBox);

        // --- SECTION LOBBIES ---
        VBox lobbyPanel = new VBox(10);
        lobbyPanel.setPadding(new Insets(15));
        lobbyPanel.getStyleClass().add("lobby-panel"); 

        Label lobbyTitle = new Label("SERVER BROWSER");
        lobbyTitle.getStyleClass().add("lobby-title"); 

        lobbyPanel.getChildren().add(lobbyTitle);

        // Lobbies : on passe maintenant onLobbyAction à chaque entrée
        for (int i = 1; i <= 5; i++) {
            lobbyPanel.getChildren().add(createLobbyEntry("LOBBY_" + i, (i % 4) + 1, "Partie Rapide", onLobbyAction));
        }

        ScrollPane scrollPane = new ScrollPane(lobbyPanel);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("lobby-scroll-pane"); 

        mainLayout.setRight(scrollPane);
        
        // Retro
        StackPane gridLayer = new StackPane();
        gridLayer.getStyleClass().add("retro-grid");

        StaticNoiseEffect noiseLayer = new StaticNoiseEffect(0, 0);
        noiseLayer.widthProperty().bind(this.widthProperty());
        noiseLayer.heightProperty().bind(this.heightProperty());

        StackPane scanlineLayer = new StackPane();
        scanlineLayer.getStyleClass().add("scanlines");
        scanlineLayer.setMouseTransparent(true);

        // assemblage
        this.getChildren().addAll(gridLayer, mainLayout, noiseLayer, scanlineLayer);
    }

    private Button createMenuButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("menu-btn");
        return btn;
    }

    // Méthode modifiée pour accepter une action de clic
    private VBox createLobbyEntry(String name, int players, String gameType, Runnable onCLick) {
        VBox entry = new VBox(2);
        entry.getStyleClass().add("lobby-entry");
        entry.setCursor(Cursor.HAND); // Change le curseur pour montrer que c'est cliquable

        // --- LOGIQUE DE CLIC ---
        entry.setOnMouseClicked(e -> {
            System.out.println("[UI] Tentative de connexion au " + name);
            onCLick.run();
        });

        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("lobby-entry-name");

        Label detailsLabel = new Label(String.format("PLAYERS: %d/4 | MODE: %s", players, gameType));
        detailsLabel.getStyleClass().add("lobby-entry-details");

        entry.getChildren().addAll(nameLabel, detailsLabel);
        return entry;
    }
}