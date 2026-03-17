package fr.univ.riverdeutsch.controller;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;

public class MusicManager {
    private static MediaPlayer mediaPlayer;
    private static boolean isMuted = false;

    public static void playMusic() {
        if (mediaPlayer != null) return; // Déjà en train de jouer

        try {
            URL resource = MusicManager.class.getResource("/sounds/music_background.mp3");
            if (resource == null) {
                System.err.println("Impossible de trouver la musique");
                return;
            }

            Media media = new Media(resource.toString());
            mediaPlayer = new MediaPlayer(media);

            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setVolume(0.5); // Volume à 50%

            mediaPlayer.play();
            System.out.println("Musique lancée.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean toggleMute() {
        if (mediaPlayer == null) return false;

        isMuted = !isMuted;
        mediaPlayer.setMute(isMuted);
        return isMuted;
    }
}