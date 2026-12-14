package client.controller;

import client.ViewNavigator;
import client.http.AuthApi;
import client.http.AuthApi.ApiException;
import client.http.AuthApi.SessionResponse;
import client.http.AuthApi.CurrentUser;
import client.session.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.concurrent.CompletionException;
import java.util.regex.Pattern;

/**
 * Contrôleur de la page de connexion (login-view.fxml).
 *
 * Rôles :
 *  - vérifier les champs (erreur affichée sous chaque champ) ;
 *  - appeler le backend (/api/auth/login puis /api/auth/me) ;
 *  - afficher le résultat dans la zone de message ;
 *  - afficher / masquer le mot de passe avec le bouton œil ;
 *  - ouvrir / fermer la fenêtre "Réinitialisation du mot de passe".
 */
public final class LoginController {

    // Même règle que la maquette HTML : texte@texte.texte, sans espaces
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    // Messages repris de la maquette civitrack_connexion.html
    private static final String MSG_EMAIL_REQUIRED = "Veuillez saisir votre adresse e-mail.";
    private static final String MSG_EMAIL_INVALID = "Veuillez saisir une adresse e-mail valide.";
    private static final String MSG_PASSWORD_REQUIRED = "Veuillez saisir votre mot de passe.";
    private static final String MSG_INVALID_CREDENTIALS =
            "Adresse e-mail ou mot de passe incorrect. Veuillez vérifier vos identifiants et réessayer.";
    private static final String MSG_NETWORK =
            "Impossible de contacter le serveur. Vérifiez votre connexion Internet et réessayez.";

    // ---- Page de connexion (mêmes noms que les fx:id du FXML) ----
    @FXML private Node mainContent;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private Button togglePasswordButton;
    @FXML private Button loginButton;
    @FXML private Hyperlink forgotPasswordLink;
    @FXML private VBox feedbackBox;
    @FXML private Label feedbackLabel;
    @FXML private Button retryButton;
    @FXML private Label emailError;
    @FXML private Label passwordError;

    // ---- Fenêtre "Réinitialisation du mot de passe" ----
    @FXML private StackPane recoveryOverlay;
    @FXML private TextField recoveryEmailField;
    @FXML private Label recoveryEmailError;
    @FXML private Label recoveryInfoLabel;

    private AuthApi authApi;
    private SessionManager sessionManager;
    private ViewNavigator navigator;

    /** Appelée automatiquement par JavaFX après le chargement du FXML. */
    public void initialize() {
        // Les deux champs mot de passe partagent le même texte
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        hideFeedback();
        hideFieldError(emailError, emailField);
        hideFieldError(passwordError, passwordField);
        hideFieldError(recoveryEmailError, recoveryEmailField);
        setShown(recoveryInfoLabel, false);

        // Fenêtre de réinitialisation : Échap la ferme
        recoveryOverlay.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                handleCloseRecovery();
                event.consume();
            }
        });
        // Un clic sur le fond sombre (en dehors de la carte) la ferme aussi
        recoveryOverlay.setOnMouseClicked(event -> {
            if (event.getTarget() == recoveryOverlay) {
                handleCloseRecovery();
            }
        });
    }

    public void configure(AuthApi authApi, SessionManager sessionManager) {
        this.authApi = java.util.Objects.requireNonNull(authApi);
        this.sessionManager = java.util.Objects.requireNonNull(sessionManager);
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    /** Bouton "Inscription" (en haut) et lien "Créer un compte" (en bas). */
    @FXML
    private void handleGoToRegister() {
        if (navigator != null) {
            navigator.showRegister();
        }
    }

    // =====================================================================
    // Connexion
    // =====================================================================

    /** Bouton œil : bascule entre le champ masqué et le champ en clair. */
    @FXML
    private void handleTogglePassword() {
        boolean showClear = !passwordVisibleField.isVisible();
        passwordVisibleField.setVisible(showClear);
        passwordField.setVisible(!showClear);
    }

    /** Bouton "Se connecter", touche Entrée, ou bouton "Réessayer". */
    @FXML
    private void handleLogin() {
        if (authApi == null || sessionManager == null) {
            showFeedback("Configuration du client incomplète.", "feedback-error", false);
            return;
        }

        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        char[] password = passwordField.getText() == null
                ? new char[0] : passwordField.getText().toCharArray();

        // 1. Vérification locale des champs
        hideFeedback();
        if (!validateLoginFields(email, password)) {
            Arrays.fill(password, '\0');
            return;
        }

        // 2. Appel du backend (asynchrone : l'interface ne se bloque pas)
        loginButton.setDisable(true);
        loginButton.setText("Connexion en cours…");

        authApi.login(email, password).thenCompose(session ->
                authApi.currentUser(session.jeton()).thenApply(user -> new LoginResult(session, user))
        ).whenComplete((result, failure) -> {
            Arrays.fill(password, '\0');
            // Retour sur le thread JavaFX pour modifier l'interface
            Platform.runLater(() -> completeLogin(result, failure));
        });
    }

    /**
     * Vérifie l'e-mail et le mot de passe.
     * Comme dans la maquette, le curseur est placé sur le premier champ en erreur.
     */
    private boolean validateLoginFields(String email, char[] password) {
        TextField firstInvalid = null;

        if (email.isBlank()) {
            showFieldError(emailError, emailField, MSG_EMAIL_REQUIRED);
            firstInvalid = emailField;
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            showFieldError(emailError, emailField, MSG_EMAIL_INVALID);
            firstInvalid = emailField;
        } else {
            hideFieldError(emailError, emailField);
        }

        if (password.length == 0) {
            showFieldError(passwordError, passwordField, MSG_PASSWORD_REQUIRED);
            passwordVisibleField.getStyleClass().add("input-invalid");
            if (firstInvalid == null) {
                firstInvalid = passwordField.isVisible() ? passwordField : passwordVisibleField;
            }
        } else {
            hideFieldError(passwordError, passwordField);
            passwordVisibleField.getStyleClass().remove("input-invalid");
        }

        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return false;
        }
        return true;
    }

    private void completeLogin(LoginResult result, Throwable failure) {
        loginButton.setDisable(false);
        loginButton.setText("Se connecter");

        if (failure != null) {
            Throwable cause = failure;
            while ((cause instanceof CompletionException) && cause.getCause() != null) {
                cause = cause.getCause();
            }
            showLoginError(cause);
            return;
        }

        SessionResponse session = result.session();
        CurrentUser user = result.user();
        sessionManager.startSession(session.jeton(), user);
        passwordField.clear();
        showFeedback("Connecté : " + user.prenom() + " " + user.nom()
                + " | " + roleLabel(user.role()), "feedback-success", false);
        loginButton.setText("Connecté");
        loginButton.setDisable(true);
    }

    /** Choisit le message d'erreur selon la réponse du backend. */
    private void showLoginError(Throwable cause) {
        if (cause instanceof ApiException apiError) {
            int status = apiError.getStatusCode();
            if (status == 401) {
                // Mauvais e-mail / mot de passe (le backend renvoie aussi 401 pour un compte inactif)
                showFeedback(MSG_INVALID_CREDENTIALS, "feedback-error", false);
            } else if (status >= 500) {
                // Serveur indisponible : on propose de réessayer
                showFeedback(MSG_NETWORK, "feedback-neutral", true);
            } else {
                showFeedback(apiError.getMessage(), "feedback-error", false);
            }
        } else {
            // Backend éteint ou injoignable
            showFeedback(MSG_NETWORK, "feedback-neutral", true);
        }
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

    // =====================================================================
    // Fenêtre "Réinitialisation du mot de passe"
    // =====================================================================

    /** Lien "Mot de passe oublié ?" : ouvre la fenêtre. */
    @FXML
    private void handleOpenRecovery() {
        // On remet la fenêtre à zéro
        setShown(recoveryInfoLabel, false);
        hideFieldError(recoveryEmailError, recoveryEmailField);

        // Comme la maquette : on reprend l'e-mail déjà saisi sur la page
        String loginEmail = emailField.getText() == null ? "" : emailField.getText().trim();
        if (!loginEmail.isEmpty() && recoveryEmailField.getText().isBlank()) {
            recoveryEmailField.setText(loginEmail);
        }

        mainContent.setDisable(true);      // la page derrière n'est plus cliquable
        setShown(recoveryOverlay, true);
        recoveryEmailField.requestFocus();
    }

    /** Croix, bouton "Annuler", touche Échap ou clic sur le fond. */
    @FXML
    private void handleCloseRecovery() {
        if (!recoveryOverlay.isVisible()) {
            return;
        }
        setShown(recoveryOverlay, false);
        mainContent.setDisable(false);
        forgotPasswordLink.requestFocus(); // le curseur revient sur le lien
    }

    /** Bouton "Envoyer la demande". */
    @FXML
    private void handleSubmitRecovery() {
        setShown(recoveryInfoLabel, false);
        String email = recoveryEmailField.getText() == null ? "" : recoveryEmailField.getText().trim();

        if (email.isEmpty()) {
            showFieldError(recoveryEmailError, recoveryEmailField, MSG_EMAIL_REQUIRED);
            recoveryEmailField.requestFocus();
            return;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showFieldError(recoveryEmailError, recoveryEmailField, MSG_EMAIL_INVALID);
            recoveryEmailField.requestFocus();
            return;
        }
        hideFieldError(recoveryEmailError, recoveryEmailField);

        // Le backend n'a pas encore de route de réinitialisation :
        // on affiche le même message que la maquette.
        setShown(recoveryInfoLabel, true);
    }

    // =====================================================================
    // Petites méthodes d'affichage
    // =====================================================================

    /** Affiche ou cache un élément (et libère sa place quand il est caché). */
    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** Message global en haut de la carte. */
    private void showFeedback(String message, String styleClass, boolean showRetry) {
        feedbackLabel.setText(message);
        feedbackBox.getStyleClass().removeAll("feedback-error", "feedback-info",
                "feedback-success", "feedback-neutral");
        feedbackBox.getStyleClass().add(styleClass);
        setShown(retryButton, showRetry);
        setShown(feedbackBox, true);
    }

    private void hideFeedback() {
        feedbackLabel.setText("");
        setShown(feedbackBox, false);
    }

    /** Erreur sous un champ + bordure rouge. */
    private void showFieldError(Label errorLabel, TextField field, String message) {
        errorLabel.setText(message);
        setShown(errorLabel, true);
        if (!field.getStyleClass().contains("input-invalid")) {
            field.getStyleClass().add("input-invalid");
        }
    }

    private void hideFieldError(Label errorLabel, TextField field) {
        setShown(errorLabel, false);
        field.getStyleClass().remove("input-invalid");
    }
}
