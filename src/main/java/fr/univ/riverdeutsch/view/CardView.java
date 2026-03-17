package fr.univ.riverdeutsch.view;

import fr.univ.riverdeutsch.model.Card;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class CardView extends BorderPane {
    private final Card card;

    public CardView(Card card) {
        this.card = card;
        this.setPrefSize(80, 120);
        updateView();
    }

    public void updateView() {
        this.getChildren().clear();
        
        if (card.isFaceUp()) {
            this.setBackground(new Background(new BackgroundFill(Color.WHITE, new CornerRadii(5), Insets.EMPTY)));
            this.setBorder(new Border(new BorderStroke(Color.BLACK, BorderStrokeStyle.SOLID, new CornerRadii(5), BorderWidths.DEFAULT)));
            
            Label label = new Label(card.toString());
            label.setWrapText(true);
            label.setFont(Font.font("Arial", FontWeight.BOLD, 12));
            label.setTextFill(card.isRed() ? Color.RED : Color.BLACK);
            this.setCenter(label);
        } else {
            this.setBackground(new Background(new BackgroundFill(Color.DARKBLUE, new CornerRadii(5), Insets.EMPTY)));
            this.setBorder(new Border(new BorderStroke(Color.WHITE, BorderStrokeStyle.SOLID, new CornerRadii(5), BorderWidths.DEFAULT)));
            
            Label backLabel = new Label("?");
            backLabel.setTextFill(Color.WHITE);
            backLabel.setFont(Font.font("Arial", FontWeight.BOLD, 24));
            this.setCenter(backLabel);
        }
    }
}
