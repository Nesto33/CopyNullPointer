package fr.univ.riverdeutsch.network;

public class ServerLauncher {
    
    public static void main(String[] args) {
        // Port d'écoute local de la machine hôte
        // Commande à exécuter ensuite : ngrok tcp 8080
        int localPort = 8080;
        
        System.out.println("=========================================");
        System.out.println("  INITIALISATION DU SERVEUR RIVER DEUTSCH  ");
        System.out.println("=========================================");
        
        GameServer server = new GameServer(localPort);
        
        // Le serveur va bloquer le thread principal ici et écouter en continu
        server.start();
    }
}