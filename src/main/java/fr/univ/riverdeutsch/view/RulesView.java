package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.controller.GameEventListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

public class RulesView extends StackPane {

    private GameEventListener gameEventListener;
    private int currentPage = 0;

    private static final String[] PAGE_TITLES = {
        "BUT DU JEU",
        "DEROULEMENT D'UN TOUR",
        "LE SNAP !",
        "LE DEUTSCH !",
        "SCORE ET FIN DE MANCHE",
        "POUVOIRS DES CARTES",
        "BONUS DE MANCHE"
    };

    private Label pageTitle;
    private Label pageIndicator;
    private ScrollPane contentScroll;
    private TextFlow[] pageFlows;

    public RulesView() {
        getStylesheets().add(getClass().getResource("/css/null-pointer.css").toExternalForm());
        getStyleClass().add("menu2-background");

        // === OVERLAY LAYERS ===
        StackPane gridLayer = new StackPane();
        gridLayer.getStyleClass().add("retro-grid");
        gridLayer.setMouseTransparent(true);

        StaticNoiseEffect noiseLayer = new StaticNoiseEffect(0, 0);
        noiseLayer.widthProperty().bind(this.widthProperty());
        noiseLayer.heightProperty().bind(this.heightProperty());

        StackPane scanlineLayer = new StackPane();
        scanlineLayer.getStyleClass().add("scanlines");
        scanlineLayer.setMouseTransparent(true);

        // Pre-build all pages
        pageFlows = new TextFlow[]{
            buildPage0(), buildPage1(), buildPage2(),
            buildPage3(), buildPage4(), buildPage5(), buildPage6()
        };

        // === MAIN LAYOUT ===
        VBox mainLayout = new VBox(20);
        mainLayout.setAlignment(Pos.CENTER);
        mainLayout.setPadding(new Insets(35, 80, 25, 80));
        mainLayout.setMaxWidth(900);

        // --- TITLE ---
        Label title = new Label("REGLES DU JEU");
        title.setFont(loadFont(52));
        title.setTextFill(Color.web("#00ffff"));
        title.setStyle("-fx-effect: dropshadow(gaussian, #ff00ff, 20, 0.6, 0, 0);");

        // --- PAGE PANEL ---
        VBox pagePanel = new VBox(12);
        pagePanel.setAlignment(Pos.TOP_LEFT);
        pagePanel.setPadding(new Insets(22, 35, 22, 35));
        pagePanel.setPrefWidth(820);
        pagePanel.setPrefHeight(360);
        pagePanel.setStyle(
            "-fx-background-color: rgba(0, 0, 25, 0.90);" +
            "-fx-border-color: #00ffff;" +
            "-fx-border-width: 2px;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,255,255,0.4), 25, 0, 0, 0);"
        );

        // Page header
        HBox pageHeader = new HBox();
        pageHeader.setAlignment(Pos.CENTER_LEFT);

        pageTitle = new Label();
        pageTitle.setFont(loadFont(22));
        pageTitle.setTextFill(Color.web("#ff00ff"));
        pageTitle.setStyle("-fx-effect: dropshadow(gaussian, #00ffff, 8, 0.3, 0, 0);");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        pageIndicator = new Label();
        pageIndicator.setFont(Font.font("Courier New", 14));
        pageIndicator.setTextFill(Color.web("#ff00ff"));

        pageHeader.getChildren().addAll(pageTitle, headerSpacer, pageIndicator);

        // Separator
        Region separator = new Region();
        separator.setPrefHeight(2);
        separator.setStyle("-fx-background-color: linear-gradient(to right, #ff00ff, #00ffff, transparent);");

        // Scrollable content area
        contentScroll = new ScrollPane();
        contentScroll.setFitToWidth(true);
        contentScroll.setPrefHeight(280);
        contentScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        contentScroll.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );
        VBox.setVgrow(contentScroll, Priority.ALWAYS);

        pagePanel.getChildren().addAll(pageHeader, separator, contentScroll);

        // --- NAVIGATION ---
        HBox navBar = new HBox(30);
        navBar.setAlignment(Pos.CENTER);

        Button prevBtn = createNavButton("◄  PRÉCÉDENT");
        Button nextBtn = createNavButton("SUIVANT  ►");

        prevBtn.setOnAction(e -> { if (currentPage > 0)                    { currentPage--; updatePage(); } });
        nextBtn.setOnAction(e -> { if (currentPage < PAGE_TITLES.length - 1) { currentPage++; updatePage(); } });

        navBar.getChildren().addAll(prevBtn, nextBtn);

        // --- BACK ---
        Button backButton = createNavButton("[  RETOUR AU MENU  ]");
        backButton.setOnAction(e -> { if (gameEventListener != null) gameEventListener.onBackToMenu(); });

        mainLayout.getChildren().addAll(title, pagePanel, navBar, backButton);

        updatePage();

        getChildren().addAll(gridLayer, mainLayout, noiseLayer, scanlineLayer);
    }

    private void updatePage() {
        pageTitle.setText(PAGE_TITLES[currentPage]);
        pageIndicator.setText("[ " + (currentPage + 1) + " / " + PAGE_TITLES.length + " ]");
        contentScroll.setContent(pageFlows[currentPage]);
        contentScroll.setVvalue(0);
    }

    // ==================== PAGE BUILDERS ====================

    private TextFlow buildPage0() {
        return tf(
            n("Soyez le joueur avec le "), cy("MOINS de points"),
            n(" à la fin des "), cy("4 manches"), n(".\n\n"),
            n("Combinez vos "), cy("4 cartes"), n(" avec les "), cy("2 cartes de la "),
            ye("RIVIÈRE"), n(" pour former\nla meilleure main de "), cy("poker"), n(" possible.\n\n"),
            n("Utilisez les "), ye("POUVOIRS"), n(" de vos cartes pour piéger\nvos adversaires et prendre l'avantage.\n\n"),
            cy("► "), b("Le joueur avec le SCORE LE PLUS BAS gagne.")
        );
    }

    private TextFlow buildPage1() {
        return tf(
            cy("1. PIOCHEZ"), n(" une carte depuis la pioche.\n\n"),
            cy("2. CHOISISSEZ"), n(" votre action :\n\n"),
            n("   ► "), ye("DÉFAUSSEZ"), n(" la carte piochée\n"),
            n("     Son pouvoir ne s'active "), r("PAS"), n(".\n\n"),
            n("   ► "), ye("REMPLACEZ"), n(" une carte de votre main\n"),
            n("     La carte défaussée "), g("active son pouvoir"), n(" !\n\n"),
            cy("3. "), n("Le tour passe au joueur suivant.")
        );
    }

    private TextFlow buildPage2() {
        return tf(
            n("Si la carte au sommet de la "), cy("défausse"), n(" a le même "),
            cy("RANG"), n(" qu'une carte dans votre main,\ntentez un "), ye("SNAP"), n(" à tout moment !\n\n"),
            n("► "), g("RÉUSSITE"), n(" : Votre carte est défaussée.\n"),
            n("  Une carte en moins — avantage tactique !\n\n"),
            n("► "), r("ÉCHEC"), n(" : Vous piochez une carte pénalité.\n\n"),
            cy("NOTE"), n(" : Le snap est bloqué durant les\n"),
            n("2 premières secondes de chaque tour.")
        );
    }

    private TextFlow buildPage3() {
        return tf(
            n("Annoncé au début de votre tour, le "),
            ye("DEUTSCH"), n(" déclenche le "), cy("dernier tour"), n(" de manche.\n\n"),
            n("Chaque autre joueur joue "), cy("UNE dernière fois"),
            n(",\npuis le tour revient au déclarant.\n\n"),
            n("► "), g("VICTOIRE"), n(" du déclarant : Pari réussi !\n\n"),
            n("► "), r("DÉFAITE"), n(" du déclarant :\n"),
            n("  "), r("+10 points"), n(" de pénalité sur son score total.\n\n"),
            cy("C'est un pari risqué"), n(" — ne l'annoncez que si\nvous êtes sûr de gagner la manche !")
        );
    }

    private TextFlow buildPage4() {
        return tf(
            n("À la fin de chaque manche, les mains sont évaluées\n("),
            cy("Vos cartes"), n(" + "), cy("2 cartes rivière"), n(").\n\n"),
            b("Classement → Points de partie :\n\n"),
            cy("  1er  "), n(". . . . . . . . .  "), g("0 pt\n"),
            cy("  2ème "), n(". . . . . . . . .  "), n("5 pts\n"),
            cy("  3ème "), n(". . . . . . . . .  "), n("10 pts\n"),
            cy("  4ème "), n(". . . . . . . . .  "), r("15 pts\n\n")
        );
    }

    private TextFlow buildPage5() {
        return tf(
            ye("As  (1)   "), cy("ATTAQUE\n"),
            n("  Donnez une carte piochée à un adversaire.\n\n"),
            ye("Roi (13)  "), n("AUCUN POUVOIR\n"),
            n("  "), g("Rouge = 0 pt"), n("  /  "), r("Noir = 25 pts !\n\n"),
            ye("Dame (12) "), cy("VISION LIBRE\n"),
            n("  Regardez n'importe quelle carte.\n\n"),
            ye("Valet (11)"), cy(" ÉCHANGE\n"),
            n("  Échangez une carte avec un adversaire.\n\n"),
            ye("10 & 9    "), cy("VISION ADVERSAIRE\n"),
            n("  Regardez une carte dans la main adverse.\n\n"),
            ye("8 & 7     "), cy("VISION RIVIÈRE\n"),
            n("  Regardez une carte de la Rivière.\n\n"),
            ye("6 à 2     "), n("Aucun pouvoir.")
        );
    }

    private TextFlow buildPage6() {
        return tf(
            n("Une bonne main poker = "), cy("avantage au tour suivant"), n(" !\n\n"),
            ye("CARRÉ"), n("    (4 identiques)\n"),
            n("  → "), cy("GOD MODE"), n("     : "), g("Immunisé aux attaques.\n\n"),
            ye("FULL"), n("     (3 + 2 identiques)\n"),
            n("  → "), cy("SUPER VISION"), n(" : Voyez "), g("3"), n(" de vos 4 cartes.\n\n"),
            ye("BRELAN"), n("   (3 identiques)\n"),
            n("  → "), cy("VISION"), n("       : Voyez "), g("2"), n(" de vos 4 cartes.\n\n"),
            ye("DEUX PAIRES"), n("\n"),
            n("  → "), cy("BOUCLIER"), n("     : "), g("Bloquez"), n(" la prochaine attaque.\n\n"),
            ye("PAIRE"), n("\n"),
            n("  → "), cy("PING"), n("         : Voyez la "), g("1ère carte"), n(" de la Rivière.")
        );
    }

    // ==================== TEXT HELPERS ====================

    private Text n(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", 15));
        t.setFill(Color.web("#d0d0d0"));
        return t;
    }

    private Text cy(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        t.setFill(Color.web("#00ffff"));
        return t;
    }

    private Text ye(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        t.setFill(Color.web("#ffdd00"));
        return t;
    }

    private Text g(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        t.setFill(Color.web("#44ff88"));
        return t;
    }

    private Text r(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        t.setFill(Color.web("#ff5533"));
        return t;
    }

    private Text b(String s) {
        Text t = new Text(s);
        t.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        t.setFill(Color.web("#ffffff"));
        return t;
    }

    private TextFlow tf(Text... nodes) {
        TextFlow flow = new TextFlow(nodes);
        flow.setLineSpacing(5);
        flow.setPadding(new Insets(5, 15, 5, 5));
        return flow;
    }

    // ==================== UTILS ====================

    private Font loadFont(int size) {
        try {
            return Font.loadFont(getClass().getResourceAsStream("/fonts/Metal_Slug.ttf"), size);
        } catch (Exception e) {
            return new Font("Arial", size);
        }
    }

    private Button createNavButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("menu-btn");
        return btn;
    }

    public void setGameEventListener(GameEventListener listener) {
        this.gameEventListener = listener;
    }
}
