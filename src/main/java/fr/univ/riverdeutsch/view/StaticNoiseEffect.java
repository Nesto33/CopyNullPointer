package fr.univ.riverdeutsch.view;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

public class StaticNoiseEffect extends Canvas {
    private final Random random = new Random();
    private final GraphicsContext gc;

    public StaticNoiseEffect(double width, double height) {
        super(width, height);
        this.gc = this.getGraphicsContext2D();
        this.setOpacity(0.15); // Transparence (0.15 = subtil, 0.5 = TV cassée)
        this.setMouseTransparent(true); // Important pour cliquer au travers !

        startNoise();
    }

    private void startNoise() {
        new AnimationTimer() {
            private long lastUpdate = 0;

            @Override
            public void handle(long now) {
                // On met à jour toutes les 50ms (20 FPS) pour un effet "vieux signal"
                if (now - lastUpdate >= 50_000_000) {
                    drawNoise();
                    lastUpdate = now;
                }
            }
        }.start();
    }

    private void drawNoise() {
        double w = getWidth();
        double h = getHeight();

        // 1. On efface tout
        gc.clearRect(0, 0, w, h);

        // 2. On dessine plein de petits carrés aléatoires
        gc.setFill(Color.WHITE);

        // On dessine 500 points par frame (tu peux augmenter pour plus de densité)
        for (int i = 0; i < 500; i++) {
            double x = random.nextDouble() * w;
            double y = random.nextDouble() * h;
            // Taille variable des grains (entre 1 et 3 pixels)
            double size = random.nextDouble() * 3 + 1;

            // Astuce : On dessine des rectangles fins pour l'effet "scanline"
            gc.fillRect(x, y, size * 2, size / 2);
        }
    }
}