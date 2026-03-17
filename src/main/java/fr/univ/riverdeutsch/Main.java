package fr.univ.riverdeutsch;

import fr.univ.riverdeutsch.controller.GameEventListener;
import fr.univ.riverdeutsch.model.Card;
import fr.univ.riverdeutsch.model.Player;
import fr.univ.riverdeutsch.view.LaunchView;
import fr.univ.riverdeutsch.view.MenuView;
import fr.univ.riverdeutsch.view.RulesView;
import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.Scene;

import java.util.List;
import java.util.Map;

public class Main extends Application implements GameEventListener {

    private Scene scene;
    private MenuView menuView;
    private RulesView rulesView;

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("NULL POINTER");

        // Créer les vues
        this.menuView = new MenuView(
                () -> System.out.println("Action Options..."),
                () -> {
                    if (this.rulesView == null) {
                        this.rulesView = new RulesView();
                        this.rulesView.setGameEventListener(this);
                    }
                    this.scene.setRoot(this.rulesView);
                },
                () -> System.out.println("Action Profile...")
        );

        LaunchView launchView = new LaunchView(() -> {
            // Quand on clique sur "EXECUTE", on change le contenu de la scène pour le menu
            this.scene.setRoot(this.menuView);
        });

        // Créer la scène principale une seule fois et définir le contenu initial
        this.scene = new Scene(launchView, 1280, 720);

        primaryStage.setScene(this.scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void onTurnChanged(Player newPlayer) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onRoundStarted(int roundNumber, Map<Player, List<Card>> cardsToReveal) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onRoundEnded(List<Player> rankedPlayers) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onGameEnded(Player winner) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onGameMessage(String message, String type) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onPowerExecuted(Card card, Player source, Player target) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onCardsRevealed(List<Card> cards) {
        // Non utilisé dans ce contexte
    }

    @Override
    public void onBackToMenu() {
        if (this.scene != null && this.menuView != null) {
            this.scene.setRoot(this.menuView);
        }
    }
}
