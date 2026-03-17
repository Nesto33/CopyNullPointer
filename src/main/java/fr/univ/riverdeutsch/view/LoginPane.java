package fr.univ.riverdeutsch.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class LoginPane extends VBox {
    
    // Interface mise à jour pour inclure Host et Port
    public interface LoginHandler {
        void onLoginAttempt(String user, String host, String port);
    }

    public LoginPane(LoginHandler onLogin, Runnable onRegister) {

        this.setAlignment(Pos.CENTER);
        this.setMaxWidth(350);
        this.setSpacing(15); 
        this.setPadding(new Insets(30));
        this.getStyleClass().add("login-panel"); 

        Label loginTitle = new Label("SYSTEM_ACCESS");
        loginTitle.getStyleClass().add("login-title");

        TextField usernameField = new TextField();
        usernameField.setPromptText("USER_ID");
        usernameField.getStyleClass().add("login-input");

        // Ajout des configurations pour le tunnel ngrok
        TextField hostField = new TextField("2.tcp.eu.ngrok.io");
        hostField.setPromptText("SERVER_HOST");
        hostField.getStyleClass().add("login-input");

        TextField portField = new TextField();
        portField.setPromptText("SERVER_PORT");
        portField.getStyleClass().add("login-input");

        HBox buttonGroup = new HBox(15);
        buttonGroup.setAlignment(Pos.CENTER);

        Button loginBtn = new Button("LOGIN");
        loginBtn.getStyleClass().add("menu-btn");
        loginBtn.setStyle("-fx-font-size: 16px;");

        Button registerBtn = new Button("SIGN_UP");
        registerBtn.getStyleClass().add("menu-btn");
        registerBtn.setStyle("-fx-font-size: 16px;");

        loginBtn.setOnAction(e -> {
            String user = usernameField.getText();
            String host = hostField.getText();
            String port = portField.getText();
            
            // Transmission des paramètres réseau au handler
            onLogin.onLoginAttempt(user, host, port); 
        });

        registerBtn.setOnAction(e -> onRegister.run());

        buttonGroup.getChildren().addAll(loginBtn, registerBtn);
        this.getChildren().addAll(loginTitle, usernameField, hostField, portField, buttonGroup);
    }
}