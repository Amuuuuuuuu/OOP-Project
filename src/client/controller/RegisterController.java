package client.controller;

import client.ViewNavigator;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.regex.Pattern;

/**
 * Contrôleur de la page d'inscription citoyen (register-view.fxml).
 *
 * Rôles :
 *  - vérifier les champs (erreur affichée sous chaque champ) ;
 *  - afficher / masquer le mot de passe avec le bouton œil ;
 *  - revenir à la page de connexion.
 *
 * Le backend n'a pas encore de route d'inscription : après la vérification,
 * on affiche le même message que la maquette, et aucun compte n'est créé.
 */
public final class RegisterController {

    // Mêmes règles que la maquette HTML
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+\\d][\\d\\s().-]{5,19}$");

    // Messages repris de la maquette civitrack_inscription.html
    private static final String MSG_NAME_REQUIRED = "Veuillez saisir votre nom complet.";
    private static final String MSG_EMAIL_REQUIRED = "Veuillez saisir votre adresse e-mail.";
    private static final String MSG_EMAIL_INVALID = "Veuillez saisir une adresse e-mail valide.";
    private static final String MSG_PASSWORD_REQUIRED = "Veuillez saisir un mot de passe.";
    private static final String MSG_PHONE_INVALID = "Veuillez saisir un numéro de téléphone valide.";
    private static final String MSG_TERMS_REQUIRED =
            "Vous devez accepter les conditions générales et la politique de confidentialité.";
    private static final String MSG_API_PENDING =
            "Intégration API en attente : l'API d'inscription citoyen n'est pas encore disponible. "
            + "Aucun compte n'a été créé et aucune donnée n'a été transmise.";

    // ---- Éléments déclarés dans register-view.fxml (même nom que fx:id) ----
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private TextField phoneField;
    @FXML private CheckBox termsCheckBox;

    @FXML private Label fullNameError;
    @FXML private Label emailError;
    @FXML private Label passwordError;
    @FXML private Label phoneError;
    @FXML private Label termsError;
    @FXML private Label feedbackLabel;

    private ViewNavigator navigator;

    /** Appelée automatiquement par JavaFX après le chargement du FXML. */
    public void initialize() {
        // Les deux champs mot de passe partagent le même texte
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        setShown(feedbackLabel, false);
        hideFieldError(fullNameError, fullNameField);
        hideFieldError(emailError, emailField);
        hideFieldError(passwordError, passwordField);
        hideFieldError(phoneError, phoneField);
        hideTermsError();

        // Quand on coche la case, son erreur disparaît
        termsCheckBox.selectedProperty().addListener((obs, before, checked) -> {
            if (checked) {
                hideTermsError();
            }
        });
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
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

    /** Bouton "Connexion" (en haut) et lien "Se connecter" (en bas). */
    @FXML
    private void handleGoToLogin() {
        if (navigator != null) {
            navigator.showLogin();
        }
    }

    /** Bouton "Créer mon compte" (ou touche Entrée dans un champ). */
    @FXML
    private void handleRegister() {
        setShown(feedbackLabel, false);

        if (!validateFields()) {
            return;
        }

        // Pas encore de route d'inscription dans le backend
        feedbackLabel.setText(MSG_API_PENDING);
        setShown(feedbackLabel, true);
    }

    // =====================================================================
    // Vérification des champs
    // =====================================================================

    /**
     * Vérifie tous les champs et affiche les erreurs.
     * Le curseur est placé sur le premier champ en erreur.
     */
    private boolean validateFields() {
        String fullName = textOf(fullNameField);
        String email = textOf(emailField);
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String phone = textOf(phoneField);

        Node firstInvalid = null;

        // Nom complet (obligatoire)
        if (fullName.isEmpty()) {
            showFieldError(fullNameError, fullNameField, MSG_NAME_REQUIRED);
            firstInvalid = fullNameField;
        } else {
            hideFieldError(fullNameError, fullNameField);
        }

        // E-mail (obligatoire + format)
        if (email.isEmpty()) {
            showFieldError(emailError, emailField, MSG_EMAIL_REQUIRED);
            firstInvalid = firstInvalid != null ? firstInvalid : emailField;
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            showFieldError(emailError, emailField, MSG_EMAIL_INVALID);
            firstInvalid = firstInvalid != null ? firstInvalid : emailField;
        } else {
            hideFieldError(emailError, emailField);
        }

        // Mot de passe (obligatoire)
        if (password.isEmpty()) {
            showFieldError(passwordError, passwordField, MSG_PASSWORD_REQUIRED);
            passwordVisibleField.getStyleClass().add("input-invalid");
            Node visiblePassword = passwordField.isVisible() ? passwordField : passwordVisibleField;
            firstInvalid = firstInvalid != null ? firstInvalid : visiblePassword;
        } else {
            hideFieldError(passwordError, passwordField);
            passwordVisibleField.getStyleClass().remove("input-invalid");
        }

        // Téléphone (facultatif, mais s'il est rempli il doit être valide)
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            showFieldError(phoneError, phoneField, MSG_PHONE_INVALID);
            firstInvalid = firstInvalid != null ? firstInvalid : phoneField;
        } else {
            hideFieldError(phoneError, phoneField);
        }

        // Conditions (case obligatoire)
        if (!termsCheckBox.isSelected()) {
            termsError.setText(MSG_TERMS_REQUIRED);
            setShown(termsError, true);
            if (!termsCheckBox.getStyleClass().contains("checkbox-invalid")) {
                termsCheckBox.getStyleClass().add("checkbox-invalid");
            }
            firstInvalid = firstInvalid != null ? firstInvalid : termsCheckBox;
        } else {
            hideTermsError();
        }

        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return false;
        }
        return true;
    }

    // =====================================================================
    // Petites méthodes d'affichage
    // =====================================================================

    private static String textOf(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    /** Affiche ou cache un élément (et libère sa place quand il est caché). */
    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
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

    private void hideTermsError() {
        setShown(termsError, false);
        termsCheckBox.getStyleClass().remove("checkbox-invalid");
    }
}
