package fr.univ.riverdeutsch.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.BiConsumer;

public class LoginPane extends VBox {
    public LoginPane(BiConsumer<String, String> onLogin, Runnable onRegister) {

        this.setAlignment(Pos.CENTER);
        this.setMaxWidth(350);
        this.setSpacing(20);
        this.setPadding(new Insets(30));
        this.getStyleClass().add("login-panel"); // Le style reste dans ton CSS


        Label loginTitle = new Label("SYSTEM_ACCESS");
        loginTitle.getStyleClass().add("login-title");


        TextField usernameField = new TextField();
        usernameField.setPromptText("USER_ID");
        usernameField.getStyleClass().add("login-input");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("ACCESS_PASSWORD");
        passwordField.getStyleClass().add("login-input");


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
            String pass = passwordField.getText();
            onLogin.accept(user, pass); // On passe les infos au contrôleur
        });

        registerBtn.setOnAction(e -> onRegister.run());

        buttonGroup.getChildren().addAll(loginBtn, registerBtn);
        this.getChildren().addAll(loginTitle, usernameField, passwordField, buttonGroup);
    }

}
