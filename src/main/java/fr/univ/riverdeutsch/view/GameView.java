package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.controller.GameEventListener;
import fr.univ.riverdeutsch.model.Player;
import fr.univ.riverdeutsch.controller.GameManager;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.network.GameClient;
import fr.univ.riverdeutsch.network.GameMessage;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.*;
import javafx.scene.control.Label;
import javafx.scene.text.Font;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

public class GameView extends BorderPane implements GameEventListener {
    // Non-final pour permettre la mise à jour réseau (remplacement du GameManager sérialisé)
    private GameManager gameManager;
    private Player localPlayer;

    private final List<Card> temporaryKnowledge = new ArrayList<>();
    private final List<Transition> activeAnimations = new ArrayList<>();

    private boolean canDraw = false;
    private PauseTransition snapWindowTransition;

    // Null en mode local, non-null en mode réseau
    private final GameClient gameClient;

    /** Constructeur mode local (sans réseau) */
    public GameView(GameManager gameManager, Player localPlayer) {
        this(gameManager, localPlayer, null);
    }

    /** Constructeur mode réseau */
    public GameView(GameManager gameManager, Player localPlayer, GameClient gameClient) {
        this.gameManager = gameManager;
        this.localPlayer = localPlayer;
        this.gameClient = gameClient;

        this.getStylesheets().add(getClass().getResource("/css/null-pointer.css").toExternalForm());
        this.getStylesheets().add(getClass().getResource("/css/game-view.css").toExternalForm());
        this.getStyleClass().add("table-background");
        Font.loadFont(getClass().getResourceAsStream("/fonts/Metal_Slug.ttf"), 10);

        this.gameManager.setGameEventListener(this);

        // En mode réseau : brancher la vue sur le flux de messages du client
        if (this.gameClient != null) {
            this.gameClient.setMessageHandler(message -> {
                Platform.runLater(() -> processServerMessage(message));
            });
        }

        renderBoard();
    }

    /** Traitement des messages reçus du serveur (mode réseau uniquement) */
    private void processServerMessage(GameMessage msg) {
        String action = msg.getAction();

        if ("UPDATE_BOARD".equals(action) || "GAME_STARTED".equals(action) || "ROUND_ENDED".equals(action)) {
            // Remplacer le GameManager local par celui envoyé par le serveur
            this.gameManager = (GameManager) msg.getPayload();
            this.gameManager.setGameEventListener(this);

            // Resynchroniser le localPlayer avec l'instance du nouveau GameManager
            for (Player p : this.gameManager.getPlayers()) {
                if (p.getName().equals(this.localPlayer.getName())) {
                    this.localPlayer = p;
                    break;
                }
            }
            renderBoard();

            if ("GAME_STARTED".equals(action)) {
                onGameMessage("LA PARTIE COMMENCE !", "SUCCESS");
            } else if ("ROUND_ENDED".equals(action)) {
                List<Player> sortedPlayers = new ArrayList<>(this.gameManager.getPlayers());
                sortedPlayers.sort((a, b) -> Integer.compare(a.getTotalGamePoints(), b.getTotalGamePoints()));
                onRoundEnded(sortedPlayers);
            }
        }
    }

    @Override
    public void onTurnChanged(Player newPlayer) {
        this.canDraw = false;
        if (snapWindowTransition != null) {
            snapWindowTransition.stop();
        }
        renderBoard();
        onGameMessage("Tour de " + newPlayer.getName(), "INFO");

        PauseTransition snapWindow = new PauseTransition(Duration.seconds(2));
        snapWindow.setOnFinished(e -> {
            if (gameManager.getCurrentState() == GameManager.GameState.NORMAL) {
                this.canDraw = true;
                renderBoard();
            }
        });
        snapWindow.play();
    }

    @Override
    public void onRoundStarted(int roundNumber, java.util.Map<Player, List<Card>> cardsToReveal) {
        renderBoard();
        // Affichage temporaire des cartes initiales visibles (mode local)
        if (cardsToReveal != null && cardsToReveal.containsKey(localPlayer)) {
            showCardsTemporarily(cardsToReveal.get(localPlayer), 8.0);
        }
    }

    @Override
    public void onRoundEnded(List<Player> rankedPlayers) {
        VBox scoreOverlay = new VBox(25);
        scoreOverlay.setAlignment(Pos.CENTER);
        scoreOverlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.92); -fx-padding: 40;");

        Label title = new Label("BILAN DE LA MANCHE");
        title.setStyle("-fx-font-family: 'Metal Slug'; -fx-font-size: 35px; -fx-text-fill: #00ffff;");

        VBox table = new VBox(15);
        table.setAlignment(Pos.CENTER);

        for (int i = 0; i < rankedPlayers.size(); i++) {
            Player p = rankedPlayers.get(i);
            HBox row = new HBox(30);
            row.setAlignment(Pos.CENTER);
            row.setStyle("-fx-background-color: rgba(255,255,255,0.05); -fx-padding: 10; -fx-background-radius: 10;");

            Label name = new Label((i + 1) + ". " + p.getName().toUpperCase());
            name.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-min-width: 150;");

            Label bonus = new Label("BONUS: " + p.getNextRoundBonus().getPowerUp());
            bonus.setStyle("-fx-text-fill: #f1c40f; -fx-min-width: 200;");

            Label pts = new Label("SCORE TOTAL: " + p.getTotalGamePoints() + " pts");
            pts.setStyle("-fx-text-fill: #00ffff;");

            row.getChildren().addAll(name, bonus, pts);
            table.getChildren().add(row);
        }

        Button nextBtn = new Button("COMMENCER LA MANCHE SUIVANTE");
        nextBtn.getStyleClass().add("menu-btn");
        nextBtn.setOnAction(e -> {
            if (gameClient != null) {
                gameClient.send(new GameMessage("START_NEW_ROUND", localPlayer.getName()));
            } else {
                gameManager.startNewRound();
            }
        });

        scoreOverlay.getChildren().addAll(title, table, nextBtn);

        if (this.getCenter() instanceof StackPane root) {
            root.getChildren().add(scoreOverlay);
        }
    }

    @Override
    public void onGameEnded(Player winner) {
        VBox victoryOverlay = new VBox(20);
        victoryOverlay.setAlignment(Pos.CENTER);
        victoryOverlay.setStyle("-fx-background-color: rgba(0,0,0,0.85);");

        Label winLabel = new Label("VICTOIRE DE " + winner.getName().toUpperCase() + " !");
        winLabel.setStyle("-fx-text-fill: gold; -fx-font-size: 40px; -fx-font-family: 'Metal Slug';");

        Button exitBtn = new Button("RETOUR AU MENU");
        exitBtn.getStyleClass().add("menu-btn");
        exitBtn.setOnAction(e -> System.exit(0));

        victoryOverlay.getChildren().addAll(winLabel, exitBtn);

        if (this.getCenter() instanceof StackPane root) {
            root.getChildren().add(victoryOverlay);
        }
    }

    @Override
    public void onGameMessage(String message, String type) {
        Label notification = new Label(message.toUpperCase());
        String style = "-fx-font-family: 'Metal Slug'; -fx-font-size: 24px; -fx-padding: 20; -fx-background-radius: 10; ";

        switch (type) {
            case "WARNING" -> style += "-fx-text-fill: #f1c40f; -fx-background-color: rgba(241, 196, 15, 0.2); -fx-border-color: #f1c40f; -fx-border-width: 2;";
            case "SUCCESS" -> style += "-fx-text-fill: #00ffff; -fx-background-color: rgba(0, 255, 255, 0.2); -fx-border-color: #00ffff; -fx-border-width: 2;";
            case "INFO"    -> style += "-fx-text-fill: #ffffff; -fx-background-color: rgba(255, 255, 255, 0.1); -fx-border-color: #ffffff; -fx-border-width: 1;";
            default        -> style += "-fx-text-fill: white; -fx-background-color: rgba(0, 0, 0, 0.7);";
        }

        notification.setStyle(style);
        notification.setMouseTransparent(true);

        if (this.getCenter() instanceof StackPane root) {
            root.getChildren().add(notification);
            StackPane.setAlignment(notification, Pos.CENTER);

            ScaleTransition pulseIn = new ScaleTransition(Duration.seconds(0.3), notification);
            pulseIn.setFromX(0); pulseIn.setFromY(0);
            pulseIn.setToX(1.1); pulseIn.setToY(1.1);

            FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.3), notification);
            fadeIn.setFromValue(0); fadeIn.setToValue(1);

            PauseTransition stay = new PauseTransition(Duration.seconds(2.0));

            FadeTransition fadeOut = new FadeTransition(Duration.seconds(0.5), notification);
            fadeOut.setFromValue(1); fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> root.getChildren().remove(notification));

            new ParallelTransition(pulseIn, fadeIn).play();
            new SequentialTransition(stay, fadeOut).play();
        }
    }

    @Override
    public void onPowerExecuted(Card card, Player source, Player target) {
        System.out.println("Animation du pouvoir : " + card.getPower() + " de " + source.getName());
        if (gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET) {
            String instruction = switch (card.getPower()) {
                case PEEK_RIVER    -> "CHOISISSEZ UNE CARTE DE LA RIVIÈRE À REGARDER";
                case PEEK_OPPONENT -> "CHOISISSEZ LA CARTE D'UN ADVERSAIRE À REGARDER";
                case PEEK          -> "CHOISISSEZ UNE CARTE (RIVIÈRE OU ADVERSAIRE) À REGARDER";
                case SWAP          -> "CHOISISSEZ D'ABORD UNE DE VOS CARTES, PUIS CELLE D'UN ADVERSAIRE";
                case ATTACK        -> "CHOISISSEZ UN ADVERSAIRE À ATTAQUER";
                default            -> null;
            };
            if (instruction != null) {
                onGameMessage(instruction, "INFO");
            }
        }
        if (this.getCenter() instanceof StackPane root) {
            if (card.getPower() == Card.Power.ATTACK) {
                TranslateTransition shake = new TranslateTransition(Duration.millis(50), root);
                shake.setByX(10);
                shake.setCycleCount(6);
                shake.setAutoReverse(true);
                shake.play();
            }
        }
    }

    @Override
    public void onCardsRevealed(List<Card> cards) {
        onGameMessage("VISION ACTIVÉE ! LE TOUR PASSE DANS 5 SECONDES.", "INFO");
        temporaryKnowledge.clear();
        temporaryKnowledge.addAll(cards);
        renderBoard();
        PauseTransition visionTimer = new PauseTransition(Duration.seconds(5));
        visionTimer.setOnFinished(e -> {
            temporaryKnowledge.clear();
            gameManager.concludePowerVision();
        });
        visionTimer.play();
    }

    @Override
    public void onBackToMenu() {
        // Non utilisé ici ; implémenté pour respecter le contrat de l'interface
    }

    public void renderBoard() {
        // Arrêter toutes les animations actives avant de reconstruire
        for (Transition t : activeAnimations) t.stop();
        activeAnimations.clear();

        this.getChildren().clear();

        BorderPane boardLayer = new BorderPane();
        boardLayer.setPadding(new Insets(20));
        boardLayer.setCenter(createCenterArea());
        boardLayer.setBottom(createPlayerHandUI(localPlayer, true));
        setupOpponents(boardLayer);

        Region actionHUD = createActionHUD();

        StackPane rootContainer = new StackPane();
        rootContainer.getChildren().add(boardLayer);
        rootContainer.getChildren().add(actionHUD);

        // Overlay carte piochée (uniquement si c'est mon tour)
        Card pending = gameManager.getPendingCard();
        if (pending != null && isMyTurn()) {
            rootContainer.getChildren().add(createPendingCardOverlay(pending));
        }

        this.setCenter(rootContainer);
    }

    private boolean isMyTurn() {
        Player current = gameManager.getCurrentPlayer();
        return current != null && current.getName().equals(localPlayer.getName());
    }

    private StackPane createPendingCardOverlay(Card pending) {
        StackPane overlay = new StackPane();
        overlay.setPickOnBounds(false);

        VBox content = new VBox(20);
        content.setMaxSize(400, 450);
        content.setAlignment(Pos.CENTER);
        content.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85); -fx-background-radius: 30; " +
                "-fx-border-color: #00ffff; -fx-border-width: 2; -fx-padding: 30;");

        Label title = new Label("CARTE PIOCHÉE");
        title.getStyleClass().add("player-label");
        title.setStyle("-fx-font-size: 26px; -fx-text-fill: #00ffff;");

        CardView2 cv = new CardView2(pending, true);
        cv.setCardSize(240);

        Label instruction = new Label("CLIQUEZ SUR UNE DE VOS CARTES\nPOUR L'ÉCHANGER");
        instruction.setStyle("-fx-text-fill: white; -fx-font-style: italic; -fx-text-alignment: center;");

        Button discardBtn = new Button("JETER (DÉFAUSSE)");
        discardBtn.getStyleClass().add("menu-btn");
        discardBtn.setStyle("-fx-border-color: #e74c3c; -fx-font-size: 14px;");
        discardBtn.setOnAction(e -> {
            if (gameClient != null) {
                gameClient.send(new GameMessage("DISCARD_PENDING", localPlayer.getName()));
            } else {
                gameManager.discardPendingCard();
                renderBoard();
            }
        });

        content.getChildren().addAll(title, cv, instruction, discardBtn);
        overlay.getChildren().add(content);
        StackPane.setAlignment(content, Pos.CENTER);

        return overlay;
    }

    private void setupOpponents(BorderPane board) {
        List<Player> opponents = gameManager.getPlayers().stream()
                .filter(p -> !p.getName().equals(localPlayer.getName()))
                .toList();

        if (opponents.size() >= 1) {
            VBox topBox = createPlayerHandUI(opponents.get(0), false);
            board.setTop(topBox);
            BorderPane.setAlignment(topBox, Pos.TOP_CENTER);
        }
        if (opponents.size() >= 2) {
            VBox leftBox = createPlayerHandUI(opponents.get(1), false);
            leftBox.setRotate(90);
            board.setLeft(leftBox);
            BorderPane.setAlignment(leftBox, Pos.CENTER_LEFT);
            BorderPane.setMargin(leftBox, new Insets(0, 0, 0, -50));
        }
        if (opponents.size() >= 3) {
            VBox rightBox = createPlayerHandUI(opponents.get(2), false);
            rightBox.setRotate(-90);
            board.setRight(rightBox);
            BorderPane.setAlignment(rightBox, Pos.CENTER_RIGHT);
            BorderPane.setMargin(rightBox, new Insets(0, -50, 0, 0));
        }
    }

    private VBox createPlayerHandUI(Player player, boolean isLocal) {
        VBox container = new VBox(10);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(15));

        Label nameLabel = new Label(player.getName().toUpperCase() + (isLocal ? " (VOUS)" : ""));
        nameLabel.getStyleClass().add("player-label");

        HBox cardsBox = new HBox(15);
        cardsBox.setAlignment(Pos.CENTER);

        double cardWidth = isLocal ? 150 : 80;

        // Cartes visibles : temporaryKnowledge (local) + visibleCardsMap (réseau/both)
        List<Card> authorizedCards = gameManager.getVisibleCardsMap().get(localPlayer.getName());

        for (Card card : player.getHand()) {
            boolean shouldShow = card.isFaceUp()
                    || temporaryKnowledge.contains(card)
                    || (authorizedCards != null && authorizedCards.contains(card));

            CardView2 cv = new CardView2(card, shouldShow);
            cv.setCardSize(cardWidth);

            cv.setOnMouseClicked(e -> {
                boolean myTurn = isMyTurn();

                if (isLocal) {
                    int cardIdx = player.getHand().indexOf(card);

                    // Cible pour un pouvoir
                    if (gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET) {
                        if (!myTurn) return;
                        int playerIdx = gameManager.getPlayers().indexOf(player);
                        if (gameClient != null) {
                            gameClient.send(new GameMessage("POWER_TARGET_PLAYER", new int[]{playerIdx, cardIdx}));
                        } else {
                            gameManager.handleTargetSelected(playerIdx, cardIdx, null);
                        }
                    }
                    // Échange avec la carte piochée
                    else if (myTurn && gameManager.getPendingCard() != null) {
                        handleCardClick(card);
                    }
                    // Tentative de Snap (n'importe quand)
                    else if (gameManager.getCurrentState() == GameManager.GameState.NORMAL
                            && gameManager.getPendingCard() == null) {
                        if (gameClient != null) {
                            gameClient.send(new GameMessage("ATTEMPT_SNAP", new Object[]{localPlayer.getName(), cardIdx}));
                        } else {
                            gameManager.checkSnap(localPlayer, cardIdx);
                            renderBoard();
                        }
                    }
                } else {
                    // Carte d'un adversaire → uniquement pour cibler un pouvoir
                    if (gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET) {
                        if (!myTurn) return;
                        int playerIdx = gameManager.getPlayers().indexOf(player);
                        int cardIdx = player.getHand().indexOf(card);
                        if (gameClient != null) {
                            gameClient.send(new GameMessage("POWER_TARGET_PLAYER", new int[]{playerIdx, cardIdx}));
                        } else {
                            gameManager.handleTargetSelected(playerIdx, cardIdx, null);
                        }
                    }
                }
            });

            // Effets visuels selon l'état du jeu
            boolean isPowerWaiting = gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET;
            Card activePowerCard = gameManager.getActivePowerCard();
            Card.Power activePower = (isPowerWaiting && activePowerCard != null) ? activePowerCard.getPower() : null;
            boolean isSelf = player.getName().equals(localPlayer.getName());
            boolean isOpponent = !isSelf;

            boolean isTargetable = false;
            if (activePower != null) {
                isTargetable = switch (activePower) {
                    case PEEK_OPPONENT -> isOpponent;
                    case ATTACK        -> isOpponent;
                    case SWAP          -> true;
                    case PEEK          -> isOpponent;
                    default            -> false;
                };
            }
            if (isTargetable) {
                applyPowerTargetGlow(cv);
            } else if (isLocal && gameManager.getPendingCard() != null) {
                cv.setStyle("-fx-effect: dropshadow(gaussian, #00ffff, 20, 0.6, 0, 0); -fx-cursor: hand;");
                FadeTransition pulse = new FadeTransition(Duration.seconds(0.6), cv);
                pulse.setFromValue(1.0);
                pulse.setToValue(0.7);
                pulse.setCycleCount(FadeTransition.INDEFINITE);
                pulse.setAutoReverse(true);
                pulse.play();
                activeAnimations.add(pulse);
            } else if (isLocal) {
                setupHoverEffect(cv);
            }

            cardsBox.getChildren().add(cv);
        }

        container.getChildren().addAll(nameLabel, cardsBox);

        if (player.getisProtected()) {
            Label shieldLabel = new Label("🛡️ PROTÉGÉ");
            shieldLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold; -fx-font-family: 'Metal Slug';");
            container.getChildren().add(shieldLabel);
        }

        return container;
    }

    private VBox createCenterArea() {
        VBox centerArea = new VBox(40);
        centerArea.setAlignment(Pos.CENTER);

        // Rivière
        VBox riverSection = new VBox(10);
        riverSection.setAlignment(Pos.CENTER);
        Label riverLabel = new Label("RIVIÈRE");
        riverLabel.getStyleClass().add("river-label");

        HBox riverBox = new HBox(15);
        riverBox.setAlignment(Pos.CENTER);

        List<Card> authorizedCards = gameManager.getVisibleCardsMap().get(localPlayer.getName());

        for (Card card : gameManager.getBoard().getRiver()) {
            boolean shouldShow = card.isFaceUp()
                    || temporaryKnowledge.contains(card)
                    || (authorizedCards != null && authorizedCards.contains(card));

            CardView2 cv = new CardView2(card, shouldShow);
            cv.setCardSize(100);

            boolean isPowerWaiting = gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET;
            if (isPowerWaiting && gameManager.getActivePowerCard() != null) {
                Card.Power p = gameManager.getActivePowerCard().getPower();
                if (p == Card.Power.PEEK_RIVER || p == Card.Power.PEEK) {
                    applyPowerTargetGlow(cv);
                }
            }

            cv.setOnMouseClicked(e -> {
                if (!isMyTurn()) return;
                if (gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET) {
                    int riverIndex = gameManager.getBoard().getRiver().indexOf(card);
                    if (gameClient != null) {
                        gameClient.send(new GameMessage("POWER_TARGET_RIVER", riverIndex));
                    } else {
                        gameManager.handleTargetSelected(null, null, riverIndex);
                    }
                }
            });
            riverBox.getChildren().add(cv);
        }
        riverSection.getChildren().addAll(riverLabel, riverBox);

        // Piles
        HBox pilesBox = new HBox(60);
        pilesBox.setAlignment(Pos.CENTER);

        boolean myTurn = isMyTurn();
        boolean drawAuthorized = this.canDraw
                && myTurn
                && gameManager.getPendingCard() == null
                && gameManager.getCurrentState() == GameManager.GameState.NORMAL;

        Label piocheLabel = new Label("PIOCHE (" + gameManager.getBoard().getDeckSize() + ")");
        piocheLabel.getStyleClass().add("pile-label");

        VBox deckBox = new VBox(5, piocheLabel, new CardView2(null, false));
        deckBox.setAlignment(Pos.CENTER);

        if (drawAuthorized) {
            deckBox.setStyle("-fx-cursor: hand; -fx-effect: dropshadow(gaussian, #00ffff, 15, 0.5, 0, 0);");
            deckBox.setOnMouseClicked(e -> {
                if (gameClient != null) {
                    gameClient.send(new GameMessage("PLAYER_DRAW", localPlayer.getName()));
                } else {
                    gameManager.playerDrawsFromDeck(localPlayer);
                    renderBoard();
                }
            });
        } else {
            deckBox.setOpacity(0.5);
            deckBox.setOnMouseClicked(e -> {
                if (myTurn) {
                    onGameMessage("PATIENTEZ... (FENÊTRE DE SNAP)", "INFO");
                }
            });
        }

        Card topDiscard = gameManager.getBoard().getDiscardPile().isEmpty() ? null : gameManager.getBoard().getDiscardPile().peek();
        Label discardLabel = new Label("DÉFAUSSE");
        discardLabel.getStyleClass().add("discard-label");
        VBox discardBox = new VBox(5, discardLabel, new CardView2(topDiscard, topDiscard != null));
        discardBox.setAlignment(Pos.CENTER);

        pilesBox.getChildren().addAll(deckBox, discardBox);
        centerArea.getChildren().addAll(riverSection, pilesBox);

        return centerArea;
    }

    private AnchorPane createActionHUD() {
        AnchorPane anchor = new AnchorPane();
        anchor.setPickOnBounds(false);

        boolean myTurn = isMyTurn();
        boolean hasPending = gameManager.getPendingCard() != null;
        boolean powerActive = gameManager.getCurrentState() == GameManager.GameState.WAITING_FOR_POWER_TARGET;

        // Bouton DEUTSCH
        if (myTurn && !hasPending && !powerActive
                && gameManager.getCurrentState() != GameManager.GameState.ANNOUNCEMENT) {
            Button deutschBtn = new Button("DEUTSCH !");
            deutschBtn.getStyleClass().add("menu-btn");
            deutschBtn.setStyle("-fx-border-color: #ff00ff; -fx-font-size: 16px;");
            deutschBtn.setOnAction(e -> {
                if (gameClient != null) {
                    gameClient.send(new GameMessage("CALL_DEUTSCH", localPlayer.getName()));
                } else {
                    gameManager.declareDeutsch(localPlayer);
                    renderBoard();
                }
            });
            AnchorPane.setBottomAnchor(deutschBtn, 30.0);
            AnchorPane.setRightAnchor(deutschBtn, 30.0);
            anchor.getChildren().add(deutschBtn);
        }

        // HUD de la Phase d'Annonce (vote rivière)
        if (gameManager.getCurrentState() == GameManager.GameState.ANNOUNCEMENT) {
            if (!gameManager.getRiverChoices().containsKey(localPlayer.getName())) {
                VBox choiceBox = new VBox(10);
                choiceBox.setAlignment(Pos.CENTER);
                choiceBox.setStyle("-fx-background-color: rgba(0,0,0,0.8); -fx-padding: 20; " +
                        "-fx-background-radius: 10; -fx-border-color: #f1c40f; -fx-border-width: 2;");

                Label lbl = new Label("VOULEZ-VOUS UTILISER LA RIVIÈRE ?");
                lbl.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-family: 'Metal Slug';");

                HBox btns = new HBox(20);
                btns.setAlignment(Pos.CENTER);

                Button btnYes = new Button("OUI");
                btnYes.getStyleClass().add("menu-btn");
                btnYes.setStyle("-fx-border-color: #2ecc71; -fx-text-fill: #2ecc71;");
                btnYes.setOnAction(e -> sendRiverChoice(true));

                Button btnNo = new Button("NON");
                btnNo.getStyleClass().add("menu-btn");
                btnNo.setStyle("-fx-border-color: #e74c3c; -fx-text-fill: #e74c3c;");
                btnNo.setOnAction(e -> sendRiverChoice(false));

                btns.getChildren().addAll(btnYes, btnNo);
                choiceBox.getChildren().addAll(lbl, btns);

                AnchorPane.setBottomAnchor(choiceBox, 50.0);
                AnchorPane.setLeftAnchor(choiceBox, 50.0);
                anchor.getChildren().add(choiceBox);
            } else {
                Label waitLbl = new Label("EN ATTENTE DES AUTRES JOUEURS...");
                waitLbl.setStyle("-fx-text-fill: yellow; -fx-font-size: 16px; -fx-font-family: 'Metal Slug'; " +
                        "-fx-background-color: rgba(0,0,0,0.8); -fx-padding: 10;");
                AnchorPane.setBottomAnchor(waitLbl, 50.0);
                AnchorPane.setLeftAnchor(waitLbl, 50.0);
                anchor.getChildren().add(waitLbl);
            }
        }

        return anchor;
    }

    /** Envoi du choix de la rivière (mode réseau ou local) */
    private void sendRiverChoice(boolean choice) {
        if (gameClient != null) {
            gameClient.send(new GameMessage("RIVER_CHOICE", new Object[]{localPlayer.getName(), choice}));
        } else {
            gameManager.submitRiverChoice(localPlayer, choice);
            renderBoard();
        }
    }

    private void setupHoverEffect(CardView2 cv) {
        cv.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(100), cv);
            st.setToX(1.15); st.setToY(1.15);
            cv.setViewOrder(-1.0);
            st.play();
        });
        cv.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(100), cv);
            st.setToX(1.0); st.setToY(1.0);
            cv.setViewOrder(0.0);
            st.play();
        });
    }

    private void applyPowerTargetGlow(CardView2 cv) {
        cv.setStyle("-fx-effect: dropshadow(gaussian, #a855f7, 30, 0.9, 0, 0); -fx-cursor: hand;");
        cv.setScaleX(1.05);
        cv.setScaleY(1.05);

        FadeTransition pulse = new FadeTransition(Duration.millis(600), cv);
        pulse.setFromValue(1.0);
        pulse.setToValue(0.55);
        pulse.setCycleCount(FadeTransition.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        activeAnimations.add(pulse);
        cv.setUserData(pulse);
    }

    private void handleCardClick(Card card) {
        if (gameManager.getPendingCard() != null && isMyTurn()) {
            int index = localPlayer.getHand().indexOf(card);
            if (gameClient != null) {
                gameClient.send(new GameMessage("SWAP_PENDING_CARD", index));
            } else {
                gameManager.replaceCardWithPending(index);
                renderBoard();
            }
        }
    }

    public void showCardsTemporarily(List<Card> cards, double seconds) {
        temporaryKnowledge.clear();
        temporaryKnowledge.addAll(cards);
        renderBoard();

        PauseTransition delay = new PauseTransition(Duration.seconds(seconds));
        delay.setOnFinished(event -> {
            temporaryKnowledge.clear();
            renderBoard();
        });
        delay.play();
    }
}
