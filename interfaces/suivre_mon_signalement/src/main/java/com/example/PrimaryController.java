package com.example;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.regex.Pattern;

public class PrimaryController {

    private static final Pattern REF_PATTERN = Pattern.compile("^CT-\\d{4}-\\d{5}$");

    @FXML private TextField trackRefField;
    @FXML private PasswordField trackCodePasswordField;
    @FXML private TextField trackCodeTextField;
    @FXML private Button toggleCodeBtn;
    @FXML private Button trackSubmitBtn;

    @FXML private Label errTrackRefLabel;
    @FXML private Label errTrackCodeLabel;

    @FXML private HBox loadingBanner;
    @FXML private VBox errorGenericBanner;
    @FXML private VBox errorNetworkBanner;
    @FXML private VBox resultSection;
    @FXML private Label resultRefLabel;

    @FXML private HBox toastContainer;
    @FXML private Label toastMessageLabel;

    @FXML private Button demoInitialBtn;
    @FXML private Button demoSuccessBtn;
    @FXML private Button demoAuthErrBtn;
    @FXML private Button demoNetErrBtn;

    private boolean isCodeVisible = false;

    @FXML
    public void initialize() {
        trackCodeTextField.textProperty().bindBidirectional(trackCodePasswordField.textProperty());
    }

    @FXML
    private void onToggleCodeVisibility() {
        isCodeVisible = !isCodeVisible;
        trackCodeTextField.setVisible(isCodeVisible);
        trackCodePasswordField.setVisible(!isCodeVisible);
        toggleCodeBtn.setText(isCodeVisible ? "🙈" : "👁");
    }

    @FXML
    private void onSubmitTracking() {
        clearValidationErrors();
        hideFeedbackBanners();

        String ref = trackRefField.getText() == null ? "" : trackRefField.getText().trim().toUpperCase();
        String code = trackCodePasswordField.getText() == null ? "" : trackCodePasswordField.getText().trim();
        trackRefField.setText(ref);

        boolean valid = true;

        if (ref.isEmpty()) {
            showFieldError(trackRefField, errTrackRefLabel, "Veuillez saisir la référence de votre signalement.");
            valid = false;
        } else if (!REF_PATTERN.matcher(ref).matches()) {
            showFieldError(trackRefField, errTrackRefLabel, "Format invalide. Exemple attendu : CT-2026-00125.");
            valid = false;
        }

        if (code.isEmpty()) {
            showFieldError(trackCodePasswordField, errTrackCodeLabel, "Veuillez saisir votre code secret de suivi.");
            trackCodeTextField.getStyleClass().add("input-field-error");
            valid = false;
        }

        if (!valid) return;

        trackSubmitBtn.setDisable(true);
        loadingBanner.setVisible(true);

        PauseTransition delay = new PauseTransition(Duration.millis(600));
        delay.setOnFinished(event -> {
            loadingBanner.setVisible(false);
            trackSubmitBtn.setDisable(false);

            if ("CT-2026-00125".equals(ref) && code.length() >= 4) {
                resultRefLabel.setText(ref);
                resultSection.setVisible(true);
                setActiveDemoButton(demoSuccessBtn);
            } else {
                errorGenericBanner.setVisible(true);
                setActiveDemoButton(demoAuthErrBtn);
            }
        });
        delay.play();
    }

    @FXML
    private void onRetryTracking() {
        hideFeedbackBanners();
        trackRefField.requestFocus();
    }

    @FXML
    private void onDemoInitial() {
        clearValidationErrors();
        hideFeedbackBanners();
        trackRefField.clear();
        trackCodePasswordField.clear();
        setActiveDemoButton(demoInitialBtn);
    }

    @FXML
    private void onDemoSuccess() {
        clearValidationErrors();
        hideFeedbackBanners();
        trackRefField.setText("CT-2026-00125");
        trackCodePasswordField.setText("DEMO-2026");
        resultRefLabel.setText("CT-2026-00125");
        resultSection.setVisible(true);
        setActiveDemoButton(demoSuccessBtn);
    }

    @FXML
    private void onDemoAuthError() {
        clearValidationErrors();
        hideFeedbackBanners();
        errorGenericBanner.setVisible(true);
        setActiveDemoButton(demoAuthErrBtn);
    }

    @FXML
    private void onDemoNetworkError() {
        clearValidationErrors();
        hideFeedbackBanners();
        errorNetworkBanner.setVisible(true);
        setActiveDemoButton(demoNetErrBtn);
    }

    @FXML private void onNavigateMap() { showToast("Navigation prototype vers : Carte publique (/public/map)"); }
    @FXML private void onNavigateNewReport() { showToast("Navigation prototype vers : Créer un signalement (/reports/new)"); }
    @FXML private void onNavigateLogin() { showToast("Navigation prototype vers : Connexion (/login)"); }
    @FXML private void onNavigateRegister() { showToast("Navigation prototype vers : Inscription (/register)"); }
    @FXML private void onViewPublicDetails() { showToast("Navigation prototype vers : Détails publics (/public/reports/CT-2026-00125)"); }
    @FXML private void onLinkAccount() { showToast("Action prototype : Liaison du signalement à votre compte citoyen."); }

    @FXML
    private void onCloseToast() {
        toastContainer.setVisible(false);
    }

    private void showToast(String message) {
        toastMessageLabel.setText(message);
        toastContainer.setVisible(true);
    }

    private void showFieldError(Control field, Label errorLabel, String message) {
        if (!field.getStyleClass().contains("input-field-error")) {
            field.getStyleClass().add("input-field-error");
        }
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void clearValidationErrors() {
        trackRefField.getStyleClass().remove("input-field-error");
        trackCodePasswordField.getStyleClass().remove("input-field-error");
        trackCodeTextField.getStyleClass().remove("input-field-error");
        errTrackRefLabel.setVisible(false);
        errTrackCodeLabel.setVisible(false);
    }

    private void hideFeedbackBanners() {
        loadingBanner.setVisible(false);
        errorGenericBanner.setVisible(false);
        errorNetworkBanner.setVisible(false);
        resultSection.setVisible(false);
    }

    private void setActiveDemoButton(Button activeBtn) {
        Button[] all = {demoInitialBtn, demoSuccessBtn, demoAuthErrBtn, demoNetErrBtn};
        for (Button btn : all) {
            btn.getStyleClass().removeAll("btn-demo-active", "btn-demo");
            btn.getStyleClass().add(btn == activeBtn ? "btn-demo-active" : "btn-demo");
        }
    }
}