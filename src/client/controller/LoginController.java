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

/**
 * Contrôleur de la page de connexion (login-view.fxml).
 *
 * Rôles :
 *  - vérifier que les champs sont remplis (erreur affichée sous chaque champ) ;
 *  - appeler le backend (/api/auth/login puis /api/auth/me) ;
 *  - afficher le résultat dans feedbackLabel ;
 *  - afficher / masquer le mot de passe avec le bouton œil.
 */
public final class LoginController {

    // ---- Éléments déclarés dans login-view.fxml (même nom que fx:id) ----
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private Button togglePasswordButton;
    @FXML private Button loginButton;
    @FXML private Label feedbackLabel;
    @FXML private Label emailError;
    @FXML private Label passwordError;

    private AuthApi authApi;
    private SessionManager sessionManager;

    /** Appelée automatiquement par JavaFX après le chargement du FXML. */
    public void initialize() {
        // Les deux champs mot de passe partagent le même texte
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        hideFeedback();
        hideFieldError(emailError, emailField);
        hideFieldError(passwordError, passwordField);
    }

    public void configure(AuthApi authApi, SessionManager sessionManager) {
        this.authApi = java.util.Objects.requireNonNull(authApi);
        this.sessionManager = java.util.Objects.requireNonNull(sessionManager);
    }

    // =====================================================================
    // Actions liées au FXML
    // =====================================================================

    /** Bouton œil : bascule entre le champ masqué et le champ en clair. */
    @FXML
    private void handleTogglePassword() {
        boolean showClear = !passwordVisibleField.isVisible();
        passwordVisibleField.setVisible(showClear);
        passwordField.setVisible(!showClear);
    }

    /** Bouton "Se connecter" (ou touche Entrée dans un champ). */
    @FXML
    private void handleLogin() {
        if (authApi == null || sessionManager == null) {
            showFeedback("Configuration du client incomplète.", "feedback-error");
            return;
        }

        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        char[] password = passwordField.getText() == null
                ? new char[0] : passwordField.getText().toCharArray();

        // 1. Vérification locale des champs
        if (!validateFields(email, password)) {
            Arrays.fill(password, '\0');
            hideFeedback();
            return;
        }

        // 2. Appel du backend (asynchrone : l'interface ne se bloque pas)
        loginButton.setDisable(true);
        showFeedback("Connexion en cours...", "feedback-info");

        authApi.login(email, password).thenCompose(session ->
                authApi.currentUser(session.jeton()).thenApply(user -> new LoginResult(session, user))
        ).whenComplete((result, failure) -> {
            Arrays.fill(password, '\0');
            // Retour sur le thread JavaFX pour modifier l'interface
            Platform.runLater(() -> completeLogin(result, failure));
        });
    }

    // =====================================================================
    // Méthodes internes
    // =====================================================================

    /** Vérifie l'e-mail et le mot de passe ; renvoie true si tout est correct. */
    private boolean validateFields(String email, char[] password) {
        boolean valid = true;

        if (email.isBlank()) {
            showFieldError(emailError, emailField, "L'adresse e-mail est obligatoire.");
            valid = false;
        } else if (!email.contains("@")) {
            showFieldError(emailError, emailField, "Format d'adresse e-mail invalide.");
            valid = false;
        } else {
            hideFieldError(emailError, emailField);
        }

        if (password.length == 0) {
            showFieldError(passwordError, passwordField, "Le mot de passe est obligatoire.");
            passwordVisibleField.getStyleClass().add("input-invalid");
            valid = false;
        } else {
            hideFieldError(passwordError, passwordField);
            passwordVisibleField.getStyleClass().remove("input-invalid");
        }
        return valid;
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
            showFeedback(message, "feedback-error");
            return;
        }

        SessionResponse session = result.session();
        CurrentUser user = result.user();
        sessionManager.startSession(session.jeton(), user);
        passwordField.clear();
        showFeedback("Connecté : " + user.prenom() + " " + user.nom()
                + " | " + roleLabel(user.role()), "feedback-success");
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

    // ---- Message global en haut de la carte ----
    private void showFeedback(String message, String styleClass) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-info", "feedback-success");
        feedbackLabel.getStyleClass().add(styleClass);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private void hideFeedback() {
        feedbackLabel.setText("");
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false); // ne prend plus de place
    }

    // ---- Erreurs sous les champs ----
    private void showFieldError(Label errorLabel, TextField field, String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        if (!field.getStyleClass().contains("input-invalid")) {
            field.getStyleClass().add("input-invalid");
        }
    }

    private void hideFieldError(Label errorLabel, TextField field) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        field.getStyleClass().remove("input-invalid");
    }
}
