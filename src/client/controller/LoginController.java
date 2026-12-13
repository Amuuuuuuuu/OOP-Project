package client.controller;

import client.http.AuthApi;
import client.http.AuthApi.ApiException;
import client.http.AuthApi.SessionResponse;
import client.http.AuthApi.CurrentUser;
import client.session.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.Arrays;
import java.util.concurrent.CompletionException;

public final class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label feedbackLabel;

    private AuthApi authApi;
    private SessionManager sessionManager;

    public void initialize() {
        feedbackLabel.setText("");
    }

    public void configure(AuthApi authApi, SessionManager sessionManager) {
        this.authApi = java.util.Objects.requireNonNull(authApi);
        this.sessionManager = java.util.Objects.requireNonNull(sessionManager);
    }

    @FXML
    private void handleLogin() {
        if (authApi == null || sessionManager == null) {
            showError("Configuration du client incomplète.");
            return;
        }

        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        char[] password = passwordField.getText() == null
                ? new char[0] : passwordField.getText().toCharArray();

        if (email.isBlank() || password.length == 0) {
            Arrays.fill(password, '\0');
            showError("Saisissez votre adresse email et votre mot de passe.");
            return;
        }

        loginButton.setDisable(true);
        feedbackLabel.setStyle("-fx-text-fill: #526174;");
        feedbackLabel.setText("Connexion en cours...");

        authApi.login(email, password).thenCompose(session ->
                authApi.currentUser(session.jeton()).thenApply(user -> new LoginResult(session, user))
        ).whenComplete((result, failure) -> {
            Arrays.fill(password, '\0');
            Platform.runLater(() -> completeLogin(result, failure));
        });
    }

    private void completeLogin(LoginResult result, Throwable failure) {
        loginButton.setDisable(false);
        if (failure != null) {
            Throwable cause = failure;
            while ((cause instanceof CompletionException) && cause.getCause() != null) {
                cause = cause.getCause();
            }
            String message = cause instanceof ApiException
                    ? cause.getMessage()
                    : "Backend inaccessible. Vérifiez qu'il est démarré.";
            showError(message);
            return;
        }

        SessionResponse session = result.session();
        CurrentUser user = result.user();
        sessionManager.startSession(session.jeton(), user);
        passwordField.clear();
        feedbackLabel.setStyle("-fx-text-fill: #287a4b;");
        feedbackLabel.setText("Connecté : " + user.prenom() + " " + user.nom()
                + " | " + roleLabel(user.role()));
        loginButton.setText("Connecté");
        loginButton.setDisable(true);
    }

    private static String roleLabel(String role) {
        return switch (role) {
            case "CITOYEN" -> "Citoyen";
            case "AGENT" -> "Agent";
            case "ADMINISTRATEUR" -> "Administrateur";
            default -> "Rôle non reconnu";
        };
    }

    private record LoginResult(SessionResponse session, CurrentUser user) { }

    private void showError(String message) {
        feedbackLabel.setStyle("-fx-text-fill: #b42318;");
        feedbackLabel.setText(message);
    }
}
