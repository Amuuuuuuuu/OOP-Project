package com.example;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class PrimaryController {

    private final ReportWizardState state = new ReportWizardState();
    private int currentStep = 1;

    private static final List<String> STEP_TITLES = List.of(
            "Description", "Localisation", "Questionnaire",
            "Photos", "Vérification", "Confirmation"
    );

    @FXML private HBox toastBanner;
    @FXML private Label toastMessage;
    @FXML private Label stepCounterBadge;
    @FXML private ToggleButton anonModeBtn;
    @FXML private ToggleButton citizenModeBtn;
    @FXML private GridPane stepperGrid;

    @FXML private VBox step1Panel;
    @FXML private VBox step2Panel;
    @FXML private VBox step3Panel;
    @FXML private VBox step4Panel;
    @FXML private VBox step5Panel;
    @FXML private VBox step6Panel;

    // Étape 1
    @FXML private TextField titreField;
    @FXML private Label titreCounter;
    @FXML private Label errTitre;
    @FXML private TextArea descField;
    @FXML private Label descCounter;
    @FXML private Label errDesc;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private Label errCategory;

    // Étape 2
    @FXML private TextField locSearchInput;
    @FXML private HBox locStatusBanner;
    @FXML private Label locStatusText;
    @FXML private VBox mapMarker;
    @FXML private TextField latField;
    @FXML private Label errLat;
    @FXML private TextField lngField;
    @FXML private Label errLng;
    @FXML private TextField addressField;
    @FXML private ComboBox<String> zoneCombo;

    // Étape 3
    @FXML private Label qCategorySubtitle;
    @FXML private ToggleButton qReadyBtn;
    @FXML private ToggleButton qLoadingBtn;
    @FXML private ToggleButton qErrorBtn;
    @FXML private VBox qLoadingState;
    @FXML private VBox qErrorState;
    @FXML private VBox qQuestionsContainer;

    // Étape 4
    @FXML private VBox dropzone;
    @FXML private VBox photosPreviewList;

    // Étape 5
    @FXML private VBox reviewSummaryContent;
    @FXML private ToggleButton simSuccessBtn;
    @FXML private ToggleButton simErrorBtn;

    // Étape 6
    @FXML private VBox submitLoadingView;
    @FXML private VBox submitSuccessView;
    @FXML private VBox submitErrorView;
    @FXML private Label resReference;
    @FXML private Label resDate;
    @FXML private VBox resAnonymousBox;
    @FXML private Label resSecretCode;
    @FXML private HBox resCitizenActions;
    @FXML private Label errOperationId;

    // Pied de page
    @FXML private HBox wizardFooter;
    @FXML private Button prevBtn;
    @FXML private Button nextBtn;
    @FXML private Button submitBtn;

    @FXML
    public void initialize() {
        // Groupes de boutons bascule
        ToggleGroup authGroup = new ToggleGroup();
        anonModeBtn.setToggleGroup(authGroup);
        citizenModeBtn.setToggleGroup(authGroup);

        ToggleGroup qGroup = new ToggleGroup();
        qReadyBtn.setToggleGroup(qGroup);
        qLoadingBtn.setToggleGroup(qGroup);
        qErrorBtn.setToggleGroup(qGroup);

        ToggleGroup simGroup = new ToggleGroup();
        simSuccessBtn.setToggleGroup(simGroup);
        simErrorBtn.setToggleGroup(simGroup);

        // Initialisation des listes déroulantes
        categoryCombo.getItems().addAll(
                "Nid-de-poule",
                "Dégradation de chaussée",
                "Trottoir endommagé",
                "Occupation illégale du trottoir",
                "Stationnement gênant"
        );

        zoneCombo.getItems().addAll(
                "Détection automatique / non précisée",
                "Secteur prototype A",
                "Secteur prototype B",
                "Secteur prototype C"
        );

        // Écouteurs de saisie
        titreField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > 120) {
                titreField.setText(newVal.substring(0, 120));
                return;
            }
            state.titre = newVal;
            titreCounter.setText(newVal.length() + " / 120");
            setVisibleManaged(errTitre, false);
        });

        descField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > 1000) {
                descField.setText(newVal.substring(0, 1000));
                return;
            }
            state.description = newVal;
            descCounter.setText(newVal.length() + " / 1000");
            setVisibleManaged(errDesc, false);
        });

        categoryCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            state.category = newVal != null ? newVal : "";
            state.dynamicAnswers.clear();
            setVisibleManaged(errCategory, false);
        });

        latField.textProperty().addListener((o, ov, nv) -> {
            state.latitude = nv;
            setVisibleManaged(errLat, false);
        });
        lngField.textProperty().addListener((o, ov, nv) -> {
            state.longitude = nv;
            setVisibleManaged(errLng, false);
        });
        addressField.textProperty().addListener((o, ov, nv) -> state.address = nv);
        zoneCombo.valueProperty().addListener((o, ov, nv) -> state.zone = nv != null ? nv : "");

        goToStep(1);
    }

    // --- Navigation en-tête & Toast ---
    @FXML private void handleNavMap() { showToast("Navigation prototype vers : Carte publique (/public/map)"); }
    @FXML private void handleNavTrack() { showToast("Navigation prototype vers : Suivre un signalement (/public/track)"); }
    @FXML private void handleNavLogin() { showToast("Navigation prototype vers : Se connecter (/login)"); }
    @FXML private void handleNavCitizenReport() { showToast("Navigation prototype vers : Voir mon signalement"); }
    @FXML private void handleNavDashboard() { showToast("Navigation prototype vers : Tableau de bord citoyen"); }
    @FXML private void handleCloseToast() { setVisibleManaged(toastBanner, false); }

    private void showToast(String msg) {
        toastMessage.setText(msg);
        setVisibleManaged(toastBanner, true);
    }

    // --- Mode Anonyme / Citoyen ---
    @FXML
    private void handleSelectAnonMode() {
        anonModeBtn.setSelected(true);
        state.authMode = ReportWizardState.AuthMode.ANONYMOUS;
        if (currentStep == 5) renderReviewSummary();
    }

    @FXML
    private void handleSelectCitizenMode() {
        citizenModeBtn.setSelected(true);
        state.authMode = ReportWizardState.AuthMode.CITIZEN;
        if (currentStep == 5) renderReviewSummary();
    }

    // --- Étape 2 : Localisation ---
    @FXML
    private void handleSearchLocation() {
        String q = locSearchInput.getText().trim();
        showLocStatus(q.isEmpty()
                ? "Saisissez un repère puis complétez les coordonnées décimales ci-dessous."
                : "Prototype : le géocodage pour « " + q + " » n'est pas connecté. Saisissez les coordonnées.");
    }

    @FXML
    private void handleUseGps() {
        latField.setText("36.806500");
        lngField.setText("10.181500");
        placeMapPin(390, 145);
        showLocStatus("Position GPS simulée appliquée (36.806500, 10.181500).");
    }

    @FXML
    private void handleMapClick(MouseEvent event) {
        placeMapPin(event.getX(), event.getY());
        showLocStatus("Repère visuel placé sur la carte.");
    }

    private void placeMapPin(double x, double y) {
        mapMarker.setLayoutX(x - 14);
        mapMarker.setLayoutY(y - 32);
        mapMarker.setVisible(true);
    }

    private void showLocStatus(String msg) {
        locStatusText.setText(msg);
        setVisibleManaged(locStatusBanner, true);
    }

    // --- Étape 3 : Questionnaire dynamique ---
    @FXML private void handleQStateReady() { qReadyBtn.setSelected(true); switchQView("ready"); }
    @FXML private void handleQStateLoading() { qLoadingBtn.setSelected(true); switchQView("loading"); }
    @FXML private void handleQStateError() { qErrorBtn.setSelected(true); switchQView("error"); }

    private void switchQView(String mode) {
        setVisibleManaged(qLoadingState, "loading".equals(mode));
        setVisibleManaged(qErrorState, "error".equals(mode));
        setVisibleManaged(qQuestionsContainer, "ready".equals(mode));
    }

    private void renderDynamicQuestions() {
        qQuestionsContainer.getChildren().clear();
        String cat = state.category.isEmpty() ? "Général" : state.category;
        qCategorySubtitle.setText("Questions adaptées à la catégorie : " + cat);

        List<String> questions = switch (cat) {
            case "Nid-de-poule", "Dégradation de chaussée" -> List.of(
                    "Profondeur estimée de la dégradation ?",
                    "La circulation automobile ou cycliste est-elle directement entravée ?"
            );
            case "Trottoir endommagé", "Occupation illégale du trottoir" -> List.of(
                    "Le passage pour les piétons et poussettes reste-t-il praticable ?",
                    "Nature de l'obstacle ou de la dégradation constatée"
            );
            default -> List.of(
                    "Le véhicule bloque-t-il un accès (garage, passage piéton, arrêt de bus) ?",
                    "Durée approximative de la gêne constatée"
            );
        };

        for (String q : questions) {
            VBox box = new VBox(6);
            Label lbl = new Label(q);
            lbl.getStyleClass().add("field-label");
            TextField tf = new TextField(state.dynamicAnswers.getOrDefault(q, ""));
            tf.setPromptText("Votre précision...");
            tf.textProperty().addListener((o, ov, nv) -> state.dynamicAnswers.put(q, nv));
            box.getChildren().addAll(lbl, tf);
            qQuestionsContainer.getChildren().add(box);
        }
    }

    // --- Étape 4 : Photos ---
    @FXML
    private void handleChoosePhotos() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sélectionner des photos");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.webp", "*.gif")
        );
        List<File> files = chooser.showOpenMultipleDialog(dropzone.getScene().getWindow());
        if (files != null) {
            for (File f : files) {
                state.photos.add(new ReportWizardState.PhotoAttachment(
                        f.getName(), Math.max(1, f.length() / 1024) + " Ko", false
                ));
            }
            renderPhotosList();
        }
    }

    @FXML
    private void handleAddDemoPhoto() {
        state.photos.add(new ReportWizardState.PhotoAttachment(
                "exemple_voirie_" + (state.photos.size() + 1) + ".jpg", "420 Ko (exemple)", true
        ));
        renderPhotosList();
    }

    @FXML
    private void handleDragOver(DragEvent event) {
        if (event.getDragboard().hasFiles()) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    @FXML
    private void handleDragDropped(DragEvent event) {
        var db = event.getDragboard();
        if (db.hasFiles()) {
            for (File f : db.getFiles()) {
                state.photos.add(new ReportWizardState.PhotoAttachment(
                        f.getName(), Math.max(1, f.length() / 1024) + " Ko", false
                ));
            }
            renderPhotosList();
            event.setDropCompleted(true);
        }
        event.consume();
    }

    private void renderPhotosList() {
        photosPreviewList.getChildren().clear();
        for (int i = 0; i < state.photos.size(); i++) {
            final int idx = i;
            var p = state.photos.get(i);
            HBox row = new HBox(12);
            row.getStyleClass().add("sub-card");
            Label lbl = new Label("🖼 " + p.name() + " — " + p.sizeLabel());
            lbl.getStyleClass().add("field-label");
            HBox.setHgrow(lbl, javafx.scene.layout.Priority.ALWAYS);
            Button del = new Button("Supprimer");
            del.getStyleClass().add("btn-secondary");
            del.setOnAction(e -> {
                state.photos.remove(idx);
                renderPhotosList();
            });
            row.getChildren().addAll(lbl, del);
            photosPreviewList.getChildren().add(row);
        }
    }

    // --- Étape 5 : Vérification ---
    @FXML
    private void handleSimSuccess() {
        simSuccessBtn.setSelected(true);
        state.simulatedOutcome = ReportWizardState.SubmitOutcome.SUCCESS;
    }

    @FXML
    private void handleSimError() {
        simErrorBtn.setSelected(true);
        state.simulatedOutcome = ReportWizardState.SubmitOutcome.ERROR;
    }

    private void renderReviewSummary() {
        reviewSummaryContent.getChildren().clear();
        reviewSummaryContent.getChildren().addAll(
                buildReviewBlock("1. Description", 1,
                        "Titre : " + state.titre,
                        "Catégorie : " + state.category,
                        "Description : " + state.description),
                buildReviewBlock("2. Localisation", 2,
                        "Coordonnées : " + state.latitude + ", " + state.longitude,
                        "Adresse : " + (state.address.isBlank() ? "Non précisée" : state.address),
                        "Zone : " + (state.zone.isBlank() ? "Détection automatique" : state.zone)),
                buildReviewBlock("3. Questionnaire", 3,
                        state.dynamicAnswers.isEmpty()
                                ? "Aucune précision supplémentaire"
                                : String.join("\n", state.dynamicAnswers.entrySet().stream()
                                        .map(en -> "• " + en.getKey() + " : " + (en.getValue().isBlank() ? "—" : en.getValue()))
                                        .toList())),
                buildReviewBlock("4. Pièces jointes & Mode", 4,
                        "Photos attachées : " + state.photos.size(),
                        "Mode d'envoi : " + (state.authMode == ReportWizardState.AuthMode.ANONYMOUS ? "Visiteur anonyme" : "Citoyen connecté"))
        );
    }

    private VBox buildReviewBlock(String title, int editStep, String... lines) {
        VBox box = new VBox(6);
        box.getStyleClass().add("sub-card");
        HBox header = new HBox();
        Label lbl = new Label(title);
        lbl.getStyleClass().add("card-title");
        javafx.scene.layout.Region sp = new javafx.scene.layout.Region();
        HBox.setHgrow(sp, javafx.scene.layout.Priority.ALWAYS);
        Button edit = new Button("Modifier");
        edit.getStyleClass().add("btn-secondary");
        edit.setOnAction(e -> goToStep(editStep));
        header.getChildren().addAll(lbl, sp, edit);
        box.getChildren().add(header);
        for (String line : lines) {
            Label l = new Label(line);
            l.getStyleClass().add("body-muted");
            l.setWrapText(true);
            box.getChildren().add(l);
        }
        return box;
    }

    // --- Étape 6 : Envoi & Confirmation ---
    @FXML private void handleSubmitReport() { triggerSubmissionSimulation(); }
    @FXML private void handleRetrySubmit() { triggerSubmissionSimulation(); }
    @FXML private void handleBackToReview() { goToStep(5); }

    private void triggerSubmissionSimulation() {
        goToStep(6);
        setVisibleManaged(submitLoadingView, true);
        setVisibleManaged(submitSuccessView, false);
        setVisibleManaged(submitErrorView, false);

        PauseTransition pause = new PauseTransition(Duration.millis(800));
        pause.setOnFinished(e -> {
            setVisibleManaged(submitLoadingView, false);
            if (state.simulatedOutcome == ReportWizardState.SubmitOutcome.SUCCESS) {
                resReference.setText("DEMO-CIV-2026-" + (10000 + new Random().nextInt(89999)));
                resDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
                resSecretCode.setText("SEC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

                boolean isAnon = state.authMode == ReportWizardState.AuthMode.ANONYMOUS;
                setVisibleManaged(resAnonymousBox, isAnon);
                setVisibleManaged(resCitizenActions, !isAnon);
                setVisibleManaged(submitSuccessView, true);
            } else {
                errOperationId.setText(state.idOperation);
                setVisibleManaged(submitErrorView, true);
            }
        });
        pause.play();
    }

    // --- Navigation entre étapes ---
    @FXML
    private void handlePrevStep() {
        if (currentStep > 1) goToStep(currentStep - 1);
    }

    @FXML
    private void handleNextStep() {
        if (validateStep(currentStep)) {
            goToStep(currentStep + 1);
        }
    }

    @FXML
    private void handleRestartWizard() {
        state.reset();
        titreField.clear();
        descField.clear();
        categoryCombo.setValue(null);
        latField.clear();
        lngField.clear();
        addressField.clear();
        zoneCombo.setValue(null);
        mapMarker.setVisible(false);
        setVisibleManaged(locStatusBanner, false);
        renderPhotosList();
        goToStep(1);
    }

    private void goToStep(int step) {
        currentStep = step;
        stepCounterBadge.setText("Étape " + step + " sur 6");

        VBox[] panels = {null, step1Panel, step2Panel, step3Panel, step4Panel, step5Panel, step6Panel};
        for (int i = 1; i <= 6; i++) {
            setVisibleManaged(panels[i], i == step);
        }

        if (step == 3) renderDynamicQuestions();
        if (step == 5) renderReviewSummary();

        setVisibleManaged(wizardFooter, step < 6);
        setVisibleManaged(prevBtn, step > 1 && step < 6);
        setVisibleManaged(nextBtn, step < 5);
        setVisibleManaged(submitBtn, step == 5);

        updateStepperUI();
    }

    private void updateStepperUI() {
        stepperGrid.getChildren().clear();
        for (int i = 1; i <= 6; i++) {
            VBox cell = new VBox(2);
            cell.getStyleClass().add("step-item");
            if (i == currentStep) cell.getStyleClass().add("step-item-active");
            else if (i < currentStep) cell.getStyleClass().add("step-item-done");

            Label num = new Label((i < currentStep ? "✓ " : "") + "Étape " + i);
            num.getStyleClass().add("caption-text");
            num.setStyle("-fx-font-weight: bold;");

            Label name = new Label(STEP_TITLES.get(i - 1));
            name.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #142D4E;");

            cell.getChildren().addAll(num, name);
            stepperGrid.add(cell, i - 1, 0);
        }
    }

    private boolean validateStep(int step) {
        if (step == 1) {
            boolean ok = true;
            if (state.titre.trim().isEmpty()) {
                errTitre.setText("Le titre du signalement est obligatoire.");
                setVisibleManaged(errTitre, true);
                ok = false;
            }
            if (state.description.trim().isEmpty()) {
                errDesc.setText("La description détaillée est obligatoire.");
                setVisibleManaged(errDesc, true);
                ok = false;
            }
            if (state.category.isEmpty()) {
                errCategory.setText("Veuillez sélectionner une catégorie.");
                setVisibleManaged(errCategory, true);
                ok = false;
            }
            return ok;
        }
        if (step == 2) {
            boolean ok = true;
            try {
                double lat = Double.parseDouble(state.latitude.trim().replace(',', '.'));
                if (lat < -90 || lat > 90) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                errLat.setText("Latitude invalide (entre -90 et 90).");
                setVisibleManaged(errLat, true);
                ok = false;
            }
            try {
                double lng = Double.parseDouble(state.longitude.trim().replace(',', '.'));
                if (lng < -180 || lng > 180) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                errLng.setText("Longitude invalide (entre -180 et 180).");
                setVisibleManaged(errLng, true);
                ok = false;
            }
            return ok;
        }
        return true;
    }

    private void setVisibleManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}