package fr.univ.riverdeutsch.network;

import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Player;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class GameServer {
    private int port;
    private List<ClientHandler> clients;
    private GameManager serverGameManager;

    public GameServer(int port) {
        this.port = port;
        this.clients = new ArrayList<>();
        this.serverGameManager = new GameManager();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur démarré sur le port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                clients.add(handler);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void broadcast(GameMessage message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    // --- RÉSEAU --- : Traitement complet de toutes les actions du jeu
    public synchronized void handleClientMessage(GameMessage message, ClientHandler sender) {
        String action = message.getAction();
        Object payload = message.getPayload();

        System.out.println("Action reçue du client : " + action);

        switch (action) {
            case "CONNECT":
                String playerName = (String) payload;
                Player newPlayer = new Player(playerName);
                serverGameManager.addPlayer(newPlayer);
                System.out.println(playerName + " a rejoint le lobby. Total : " + serverGameManager.getPlayers().size() + " joueur(s).");
                break;

            case "START_MATCH":
                if (serverGameManager.getPlayers().size() >= 2) {
                    System.out.println("Lancement manuel de la partie !");
                    serverGameManager.startNewGame();
                    broadcast(new GameMessage("GAME_STARTED", serverGameManager));
                } else {
                    System.out.println("Démarrage refusé : il faut au moins 2 joueurs.");
                }
                break;

            case "START_NEW_ROUND":
                serverGameManager.startNewRound();
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;

            case "PLAYER_DRAW":
                String drawingPlayerName = (String) payload;
                Player pDraw = getPlayerByName(drawingPlayerName);
                if (pDraw != null && serverGameManager.getCurrentPlayer().equals(pDraw)) {
                    serverGameManager.playerDrawsFromDeck(pDraw);
                    broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                }
                break;

            case "SWAP_PENDING_CARD":
                int cardIndex = (int) payload;
                serverGameManager.replaceCardWithPending(cardIndex);
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;

            case "DISCARD_PENDING":
                serverGameManager.discardPendingCard();
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;

            case "CALL_DEUTSCH":
                String deutschPlayerName = (String) payload;
                Player pDeutsch = getPlayerByName(deutschPlayerName);
                if (pDeutsch != null) {
                    serverGameManager.declareDeutsch(pDeutsch);
                    broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                }
                break;

            case "POWER_TARGET_PLAYER":
                int[] targetData = (int[]) payload;
                int targetPlayerIdx = targetData[0];
                int targetCardIdx = targetData[1];
                serverGameManager.handleTargetSelected(targetPlayerIdx, targetCardIdx, null);
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;

            case "POWER_TARGET_RIVER":
                int riverIndex = (int) payload;
                serverGameManager.handleTargetSelected(null, null, riverIndex);
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;
                
            case "ATTEMPT_SNAP":
                Object[] snapData = (Object[]) payload;
                String snapperName = (String) snapData[0];
                int snapCardIdx = (int) snapData[1];
                Player pSnap = getPlayerByName(snapperName);
                if (pSnap != null) {
                    serverGameManager.checkSnap(pSnap, snapCardIdx);
                    broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                }
                break;

            case "RIVER_CHOICE":
                Object[] choiceData = (Object[]) payload;
                String chooserName = (String) choiceData[0];
                boolean useRiver = (boolean) choiceData[1];
                Player pChooser = getPlayerByName(chooserName);
                if (pChooser != null) {
                    serverGameManager.submitRiverChoice(pChooser, useRiver);
                    // NOUVEAU : Si tout le monde a voté, on envoie le signal de fin de manche
                    if (serverGameManager.getRiverChoices().size() == serverGameManager.getPlayers().size()) {
                        broadcast(new GameMessage("ROUND_ENDED", serverGameManager));
                    } else {
                        broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                    }
                }
                break;

            default:
                System.out.println("Action non reconnue : " + action);
                break;
        }
    }

    private Player getPlayerByName(String name) {
        for (Player p : serverGameManager.getPlayers()) {
            if (p.getName().equals(name)) {
                return p;
            }
        }
        return null;
    }
}