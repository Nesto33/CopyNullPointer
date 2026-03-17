package fr.univ.riverdeutsch.network;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private Socket socket;
    private GameServer server;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public ClientHandler(Socket socket, GameServer server) {
        this.socket = socket;
        this.server = server;
        try {
            this.out = new ObjectOutputStream(socket.getOutputStream());
            this.in = new ObjectInputStream(socket.getInputStream());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            Object obj;
            while ((obj = in.readObject()) != null) {
                if (obj instanceof GameMessage) {
                    // Délégation du traitement logique au serveur central
                    server.handleClientMessage((GameMessage) obj, this);
                }
            }
        } catch (Exception e) {
            System.out.println("Déconnexion d'un client.");
        }
    }

    public void sendMessage(GameMessage message) {
        try {
            out.writeObject(message);
            out.reset(); // Important pour forcer l'envoi des nouvelles données de l'objet
            out.flush();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
