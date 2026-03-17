package fr.univ.riverdeutsch.network;

public class NetworkTest {

    public static void main(String[] args) {
        new Thread(() -> {
            GameServer server = new GameServer(1234);
            System.out.println("Démarrage du serveur...");
            server.start();
        }).start();

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        GameClient client = new GameClient("localhost", 1234, message -> {
            System.out.println("RÉPONSE DU SERVEUR : Action=" + message.getAction() + " | Payload=" + message.getPayload());
        });

        System.out.println("Connexion du client...");
        client.connect();

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        GameMessage testMessage = new GameMessage("TEST_RESEAU", "Bonjour depuis le client !");
        System.out.println("Envoi du message...");
        client.send(testMessage);
    }
}