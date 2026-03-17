package fr.univ.riverdeutsch.network;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.function.Consumer;

public class GameClient {
    private String host;
    private int port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Consumer<GameMessage> onMessageReceived;

    public GameClient(String host, int port, Consumer<GameMessage> onMessageReceived) {
        this.host = host;
        this.port = port;
        this.onMessageReceived = onMessageReceived;
    }

    public void connect() {
        new Thread(() -> {
            try {
                socket = new Socket(host, port);
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                System.out.println("Connecté au serveur : " + host + ":" + port);

                Object obj;
                while ((obj = in.readObject()) != null) {
                    if (obj instanceof GameMessage msg) {
                        if (onMessageReceived != null) {
                            onMessageReceived.accept(msg);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Connexion au serveur perdue.");
            }
        }).start();
    }

    public void send(GameMessage message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.reset(); // Crucial pour envoyer les nouvelles versions des objets
                out.flush();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Permet de changer la destination des messages (passer du menu à la vue du jeu)
    public void setMessageHandler(Consumer<GameMessage> handler) {
        this.onMessageReceived = handler;
    }
}
