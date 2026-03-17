package fr.univ.riverdeutsch.view;

import javafx.animation.AnimationTimer;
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

    public LaunchView(Runnable onPlayAction) {
        Font font = Font.loadFont(getClass().getResourceAsStream("/fonts/Metal_Slug.ttf"), 10);
        System.out.println("Nom de la police chargée : " + font.getFamily());
        this.getStylesheets().add(getClass().getResource("/css/null-pointer.css").toExternalForm());
        this.getStylesheets().add(getClass().getResource("/css/login-panel.css").toExternalForm());

        this.getStyleClass().add("menu-background");



        StackPane gridLayer = new StackPane();
        gridLayer.getStyleClass().add("retro-grid");


        VBox contentBox = new VBox(40); // 40px d'espace vertical
        contentBox.setAlignment(Pos.CENTER);

        // Revoir le titre
        StackPane logoStack = createGlitchLogo("NULL POINTER");


        LoginPane loginPane = new LoginPane(
                (user, pass) -> {
                    System.out.println("Tentative de connexion : " + user);
                    // Ici, plus tard, tu appelleras ton serveur
                },
                () -> {
                    System.out.println("Redirection vers inscription");
                }
        );





        // -buttons à revoir supprimer le EXECUTE car login maintenant
        Button playBtn = createGlitchButton("EXECUTE");
        playBtn.setOnAction(e -> onPlayAction.run());

        Button quitBtn = createGlitchButton("SYSTEM_SHUTDOWN");
        quitBtn.setOnAction(e -> System.exit(0));

        contentBox.getChildren().addAll(logoStack, loginPane, playBtn, quitBtn);

        // import de la neige static
        StaticNoiseEffect noiseLayer = new StaticNoiseEffect(this.getWidth(), this.getHeight());

        noiseLayer.widthProperty().bind(this.widthProperty());
        noiseLayer.heightProperty().bind(this.heightProperty());



        StackPane scanlineLayer = new StackPane();
        scanlineLayer.getStyleClass().add("scanlines");
        scanlineLayer.setMouseTransparent(true); // Important pour pouvoir cliquer en dessous !


        this.getChildren().addAll(gridLayer, contentBox, noiseLayer, scanlineLayer);


        startGlitchAnimation();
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

    // Le moteur du chaos
    private void startGlitchAnimation() {
        new AnimationTimer() {
            private long lastUpdate = 0;

            @Override
            public void handle(long now) {
                // On ne glitch que tous les X millisecondes pour ne pas tuer le CPU
                if (now - lastUpdate >= 50_000_000) { // 0.05 secondes
                    glitchEffect();
                    lastUpdate = now;
                }
            }
        }.start();
    }

    private void glitchEffect() {
        // Probabilité de glitch (5% du temps, gros glitch, sinon calme)
        if (random.nextDouble() > 0.90) {
            // GROS GLITCH
            double shiftX = random.nextInt(10) - 5; // Décalage X
            double shiftY = random.nextInt(5) - 2;  // Décalage Y

            // On sépare les couches couleurs
            titleCyan.setTranslateX(-shiftX * 2);
            titleMagenta.setTranslateX(shiftX * 2);

            titleWhite.setTranslateY(shiftY);

            // Parfois, le texte disparait brièvement
            titleWhite.setVisible(random.nextBoolean());

        } else {
            // RETOUR AU CALME (ou presque)
            titleCyan.setTranslateX(-2);
            titleMagenta.setTranslateX(2);
            titleWhite.setTranslateY(0);
            titleWhite.setVisible(true);
        }
    }
}