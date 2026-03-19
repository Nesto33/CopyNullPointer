package fr.univ.riverdeutsch.network;

import fr.univ.riverdeutsch.controller.GameEventListener;
import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GameServer {
    private final int port;
    private final List<ClientHandler> clients;
    private final GameManager serverGameManager;

    // Flags pour détecter les fins de manche/partie déclenchées automatiquement
    // depuis nextTurn() (cas Deutsch), qui ne passent pas par handleClientMessage
    private boolean roundJustEnded = false;
    private boolean gameJustEnded = false;

    public GameServer(int port) {
        this.port = port;
        this.clients = new ArrayList<>();
        this.serverGameManager = new GameManager();
        setupServerListener();
    }

    /**
     * Listener côté serveur : détecte les événements déclenchés automatiquement
     * par la logique de jeu (ex : fin de manche via nextTurn() après DEUTSCH).
     * handleClientMessage décide ensuite quel message broadcaster.
     */
    private void setupServerListener() {
        serverGameManager.setGameEventListener(new GameEventListener() {
            @Override
            public void onRoundEnded(List<Player> rankedPlayers) {
                roundJustEnded = true;
            }

            @Override
            public void onGameEnded(Player winner) {
                gameJustEnded = true;
            }

            // Les autres événements sont traités via les broadcasts de handleClientMessage
            @Override public void onTurnChanged(Player newPlayer) {}
            @Override public void onRoundStarted(int roundNumber, Map<Player, List<Card>> cardsToReveal) {}
            @Override public void onGameMessage(String message, String type) {}
            @Override public void onPowerExecuted(Card card, Player source, Player target) {}
            @Override public void onCardsRevealed(List<Card> cards) {}
            @Override public void onBackToMenu() {}
        });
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

    /**
     * Après chaque action de jeu, envoie le bon message :
     * ROUND_ENDED si la manche vient de se terminer (Deutsch arrivé au bout),
     * GAME_ENDED si la partie est finie, UPDATE_BOARD sinon.
     */
    private void broadcastAfterAction() {
        if (gameJustEnded) {
            gameJustEnded = false;
            broadcast(new GameMessage("GAME_ENDED", serverGameManager));
        } else if (roundJustEnded) {
            roundJustEnded = false;
            broadcast(new GameMessage("ROUND_ENDED", serverGameManager));
        } else {
            broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
        }
    }

    public synchronized void handleClientMessage(GameMessage message, ClientHandler sender) {
        String action = message.getAction();
        Object payload = message.getPayload();

        System.out.println("Action reçue du client : " + action);

        switch (action) {
            case "CONNECT": {
                String playerName = (String) payload;
                Player newPlayer = new Player(playerName);
                serverGameManager.addPlayer(newPlayer);
                System.out.println(playerName + " a rejoint le lobby. Total : "
                        + serverGameManager.getPlayers().size() + " joueur(s).");
                // Pas de broadcast : attendre START_MATCH
                break;
            }

            case "START_MATCH": {
                if (serverGameManager.getPlayers().size() >= 2) {
                    System.out.println("Lancement de la partie !");
                    serverGameManager.startNewGame();
                    broadcast(new GameMessage("GAME_STARTED", serverGameManager));
                } else {
                    System.out.println("Démarrage refusé : il faut au moins 2 joueurs.");
                }
                break;
            }

            case "START_NEW_ROUND": {
                serverGameManager.startNewRound();
                broadcastAfterAction(); // peut être GAME_ENDED si roundCount >= 4
                break;
            }

            case "PLAYER_DRAW": {
                String drawingPlayerName = (String) payload;
                Player pDraw = getPlayerByName(drawingPlayerName);
                if (pDraw != null && serverGameManager.getCurrentPlayer() != null
                        && serverGameManager.getCurrentPlayer().getName().equals(drawingPlayerName)) {
                    serverGameManager.playerDrawsFromDeck(pDraw);
                }
                // playerDrawsFromDeck ne déclenche aucun événement listener → UPDATE_BOARD direct
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;
            }

            case "SWAP_PENDING_CARD": {
                int cardIndex = (int) payload;
                serverGameManager.replaceCardWithPending(cardIndex);
                // Peut déclencher onRoundEnded (via nextTurn si isFinalTurn) ou onPowerExecuted
                broadcastAfterAction();
                break;
            }

            case "DISCARD_PENDING": {
                serverGameManager.discardPendingCard();
                // Peut déclencher onRoundEnded (via nextTurn si isFinalTurn)
                broadcastAfterAction();
                break;
            }

            case "CALL_DEUTSCH": {
                String deutschPlayerName = (String) payload;
                Player pDeutsch = getPlayerByName(deutschPlayerName);
                if (pDeutsch != null) {
                    serverGameManager.declareDeutsch(pDeutsch);
                    // declareDeutsch → nextTurn → peut déclencher onRoundEnded immédiatement (2 joueurs)
                    broadcastAfterAction();
                }
                break;
            }

            case "POWER_TARGET_PLAYER": {
                int[] targetData = (int[]) payload;
                serverGameManager.handleTargetSelected(targetData[0], targetData[1], null);
                broadcastAfterAction();
                break;
            }

            case "POWER_TARGET_RIVER": {
                int riverIndex = (int) payload;
                serverGameManager.handleTargetSelected(null, null, riverIndex);
                broadcastAfterAction();
                break;
            }

            case "ATTEMPT_SNAP": {
                Object[] snapData = (Object[]) payload;
                String snapperName = (String) snapData[0];
                int snapCardIdx = (int) snapData[1];
                Player pSnap = getPlayerByName(snapperName);
                if (pSnap != null) {
                    serverGameManager.checkSnap(pSnap, snapCardIdx);
                }
                // Snap ne déclenche jamais de fin de manche directement
                broadcast(new GameMessage("UPDATE_BOARD", serverGameManager));
                break;
            }

            default:
                System.out.println("Action non reconnue : " + action);
                break;
        }
    }

    private Player getPlayerByName(String name) {
        for (Player p : serverGameManager.getPlayers()) {
            if (p.getName().equals(name)) return p;
        }
        return null;
    }
}
