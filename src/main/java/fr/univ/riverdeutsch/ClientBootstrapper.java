package fr.univ.riverdeutsch;

/**
 * Classe de démarrage (Bootstrapper) pour l'exécutable Client.
 * Indispensable pour contourner les restrictions de modules JavaFX dans un Fat JAR.
 */
public class ClientBootstrapper {
    public static void main(String[] args) {
        // Délègue le lancement à la vraie classe JavaFX
        Main.main(args);
    }
}