package com.example;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class PrimaryController {

    @FXML private HBox toastContainer;
    @FXML private Label toastMessage;

    @FXML private Button btnStateNormal;
    @FXML private Button btnStateLoading;
    @FXML private Button btnStateError;

    @FXML private TextField searchInput;
    @FXML private Button clearSearchBtn;
    @FXML private ComboBox<String> filterCategory;
    @FXML private ComboBox<String> filterStatus;
    @FXML private ComboBox<String> filterDate;
    @FXML private ComboBox<String> filterZone;
    @FXML private Label resultCountLabel;
    @FXML private FlowPane activeFilterChips;

    @FXML private StackPane mapClipContainer;
    @FXML private Group mapZoomGroup;
    @FXML private Pane mapCanvasPane;
    @FXML private Label zoomLevelLabel;
    @FXML private VBox desktopPreviewCard;

    @FXML private StackPane mapEmptyOverlay;
    @FXML private StackPane mapLoadingOverlay;
    @FXML private StackPane mapErrorOverlay;

    private final Pane markersLayer = new Pane();
    private final List<Signalement> allReports = new ArrayList<>();
    private Signalement selectedReport = null;
    private double zoomScale = 1.0;

    private static class Signalement {
        final String id;
        final String title;
        final String category;
        final String statusCode;
        final String statusLabel;
        final String dateFilter;
        final String dateText;
        final String zone;
        final String address;
        final String description;
        final double x;
        final double y;

        Signalement(String id, String title, String category, String statusCode, String statusLabel,
                    String dateFilter, String dateText, String zone, String address, String description,
                    double x, double y) {
            this.id = id;
            this.title = title;
            this.category = category;
            this.statusCode = statusCode;
            this.statusLabel = statusLabel;
            this.dateFilter = dateFilter;
            this.dateText = dateText;
            this.zone = zone;
            this.address = address;
            this.description = description;
            this.x = x;
            this.y = y;
        }
    }

    @FXML
    public void initialize() {
        Rectangle clip = new Rectangle();
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        clip.widthProperty().bind(mapClipContainer.widthProperty());
        clip.heightProperty().bind(mapClipContainer.heightProperty());
        mapClipContainer.setClip(clip);

        filterCategory.getItems().addAll(
                "Voir toutes les catégories", "Voirie", "Éclairage public",
                "Propreté", "Espaces verts", "Mobilier urbain"
        );
        filterCategory.getSelectionModel().selectFirst();

        filterStatus.getItems().addAll(
                "Tous les statuts", "Validé", "Affecté",
                "Intervention programmée", "Intervention en cours", "Résolu"
        );
        filterStatus.getSelectionModel().selectFirst();

        filterDate.getItems().addAll(
                "Toutes les périodes", "Aujourd'hui",
                "7 derniers jours", "30 derniers jours"
        );
        filterDate.getSelectionModel().selectFirst();

        filterZone.getItems().addAll(
                "Toutes les zones", "Centre-ville", "Quartier Nord",
                "Quartier Sud", "Secteur Est", "Secteur Ouest"
        );
        filterZone.getSelectionModel().selectFirst();

        searchInput.textProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasText = newVal != null && !newVal.trim().isEmpty();
            clearSearchBtn.setVisible(hasText);
            clearSearchBtn.setManaged(hasText);
            applyFilters();
        });

        filterCategory.setOnAction(e -> applyFilters());
        filterStatus.setOnAction(e -> applyFilters());
        filterDate.setOnAction(e -> applyFilters());
        filterZone.setOnAction(e -> applyFilters());

        drawVectorCityMap();
        markersLayer.setPrefSize(1200, 720);
        mapCanvasPane.getChildren().add(markersLayer);

        loadDemoReports();
        applyFilters();
    }

    private void loadDemoReports() {
        allReports.clear();
        allReports.add(new Signalement(
                "SIG-2026-0142", "Nid-de-poule important sur la chaussée", "Voirie",
                "EN_COURS_INTERVENTION", "Intervention en cours",
                "Aujourd'hui", "Aujourd'hui à 09:15", "Centre-ville",
                "42 Avenue de la République",
                "Affaissement de l'enrobé sur la voie de droite nécessitant une reprise urgente.",
                595, 305
        ));
        allReports.add(new Signalement(
                "SIG-2026-0139", "Lampadaire public hors service", "Éclairage public",
                "VALIDE", "Validé",
                "7 derniers jours", "Il y a 2 jours", "Quartier Nord",
                "18 Boulevard Jean Jaurès",
                "Candélabre éteint depuis deux nuits à proximité du passage piéton.",
                650, 145
        ));
        allReports.add(new Signalement(
                "SIG-2026-0135", "Dépôt sauvage d'encombrants", "Propreté",
                "AFFECTE", "Affecté",
                "7 derniers jours", "Il y a 3 jours", "Secteur Ouest",
                "11 Rue du Parc des Tilleuls",
                "Mobilier usagé et cartons déposés sur le trottoir devant le square.",
                235, 250
        ));
        allReports.add(new Signalement(
                "SIG-2026-0128", "Branche d'arbre menaçant le sentier", "Espaces verts",
                "INTERVENTION_PROGRAMMEE", "Intervention programmée",
                "7 derniers jours", "Il y a 5 jours", "Secteur Est",
                "Allée du Jardin Botanique",
                "Branche cassée suspendue au-dessus de l'allée piétonne principale.",
                900, 440
        ));
        allReports.add(new Signalement(
                "SIG-2026-0121", "Banc public endommagé", "Mobilier urbain",
                "RESOLU", "Résolu",
                "30 derniers jours", "Il y a 9 jours", "Centre-ville",
                "Place du Rond-Point Central",
                "Lattes en bois remplacées et fixation consolidée par les équipes techniques.",
                685, 325
        ));
        allReports.add(new Signalement(
                "SIG-2026-0117", "Signalisation horizontale effacée", "Voirie",
                "VALIDE", "Validé",
                "30 derniers jours", "Il y a 12 jours", "Quartier Sud",
                "29 Rue des Écoles",
                "Marquage du passage piéton peu visible aux heures de sortie scolaire.",
                445, 445
        ));
        allReports.add(new Signalement(
                "SIG-2026-0112", "Corbeille de propreté pleine et détériorée", "Propreté",
                "RESOLU", "Résolu",
                "30 derniers jours", "Il y a 15 jours", "Secteur Est",
                "84 Avenue de la République",
                "Remplacement du bac métallique effectué par le service propreté.",
                880, 290
        ));
        allReports.add(new Signalement(
                "SIG-2026-0108", "Clignotement d'un projecteur piéton", "Éclairage public",
                "AFFECTE", "Affecté",
                "30 derniers jours", "Il y a 18 jours", "Quartier Nord",
                "5 Rue des Tilleuls",
                "Dysfonctionnement intermittent de l'éclairage le long de la piste cyclable.",
                420, 175
        ));
    }

    private void drawVectorCityMap() {
        mapCanvasPane.getChildren().clear();

        Rectangle ground = new Rectangle(1200, 720, Color.web("#EEF2F6"));
        mapCanvasPane.getChildren().add(ground);

        Rectangle park1 = createRoundedRect(90, 90, 210, 140, 12, "#DCEFE8", "#B6DDD0", 2);
        Rectangle park2 = createRoundedRect(780, 420, 240, 170, 14, "#DCEFE8", "#B6DDD0", 2);
        mapCanvasPane.getChildren().addAll(park1, park2);

        Path river = new Path(
                new MoveTo(0, 560),
                new CubicCurveTo(260, 510, 460, 600, 740, 540),
                new CubicCurveTo(940, 495, 1080, 530, 1200, 500),
                new LineTo(1200, 545),
                new CubicCurveTo(1080, 575, 940, 540, 740, 585),
                new CubicCurveTo(460, 645, 260, 555, 0, 605),
                new ClosePath()
        );
        river.setFill(Color.web("#D4E6F8"));
        mapCanvasPane.getChildren().add(river);

        double[][] blocks = {
                {340, 80, 170, 110}, {550, 80, 200, 110}, {790, 80, 210, 110},
                {110, 270, 190, 130}, {340, 230, 170, 150}, {550, 230, 200, 150},
                {790, 230, 210, 150}, {340, 420, 190, 100}, {570, 420, 170, 100}
        };
        for (double[] b : blocks) {
            mapCanvasPane.getChildren().add(
                    createRoundedRect(b[0], b[1], b[2], b[3], 6, "#FFFFFF", "#E2E8F0", 1.5)
            );
        }

        mapCanvasPane.getChildren().addAll(
                createStreet(0, 210, 1200, 210, "#FFFFFF", 12),
                createStreet(0, 400, 1200, 400, "#FFFFFF", 12),
                createStreet(320, 0, 320, 720, "#FFFFFF", 12),
                createStreet(530, 0, 530, 720, "#FFFFFF", 12),
                createStreet(770, 0, 770, 720, "#FFFFFF", 12),
                createStreet(1020, 0, 1020, 720, "#FFFFFF", 10)
        );

        mapCanvasPane.getChildren().addAll(
                createStreet(0, 305, 1200, 305, "#CBD5E1", 18),
                createStreet(0, 305, 1200, 305, "#FFFFFF", 14),
                createStreet(650, 0, 650, 720, "#CBD5E1", 18),
                createStreet(650, 0, 650, 720, "#FFFFFF", 14)
        );

        Circle rbOuter = new Circle(650, 305, 24, Color.web("#EEF2F6"));
        rbOuter.setStroke(Color.web("#CBD5E1"));
        rbOuter.setStrokeWidth(4);
        Circle rbInner = new Circle(650, 305, 10, Color.web("#DCEFE8"));
        mapCanvasPane.getChildren().addAll(rbOuter, rbInner);

        mapCanvasPane.getChildren().addAll(
                createMapText("Parc des Tilleuls", 145, 165, "#142D4E", 14, true),
                createMapText("Jardin Botanique", 845, 510, "#142D4E", 14, true),
                createMapText("QUARTIER NORD", 380, 140, "#475569", 13, true),
                createMapText("CENTRE-VILLE", 580, 290, "#142D4E", 13, true),
                createMapText("SECTEUR OUEST", 150, 340, "#475569", 13, true),
                createMapText("SECTEUR EST", 830, 310, "#475569", 13, true),
                createMapText("QUARTIER SUD", 400, 475, "#475569", 13, true),
                createMapText("Avenue de la République", 370, 299, "#64748B", 11, false),
                createMapText("Boulevard Jean Jaurès", 662, 120, "#64748B", 11, false)
        );
    }

    private Rectangle createRoundedRect(double x, double y, double w, double h, double r,
                                        String fill, String stroke, double strokeWidth) {
        Rectangle rect = new Rectangle(x, y, w, h);
        rect.setArcWidth(r * 2);
        rect.setArcHeight(r * 2);
        rect.setFill(Color.web(fill));
        rect.setStroke(Color.web(stroke));
        rect.setStrokeWidth(strokeWidth);
        return rect;
    }

    private Line createStreet(double x1, double y1, double x2, double y2, String color, double width) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(Color.web(color));
        line.setStrokeWidth(width);
        return line;
    }

    private Text createMapText(String content, double x, double y, String color, double size, boolean bold) {
        Text text = new Text(x, y, content);
        text.setFill(Color.web(color));
        text.setFont(Font.font("Segoe UI", bold ? FontWeight.BOLD : FontWeight.NORMAL, size));
        return text;
    }

    @FXML
    public void handleApplyFilters() {
        applyFilters();
    }

    @FXML
    public void handleClearSearch() {
        searchInput.clear();
    }

    @FXML
    public void handleResetFilters() {
        searchInput.clear();
        filterCategory.getSelectionModel().selectFirst();
        filterStatus.getSelectionModel().selectFirst();
        filterDate.getSelectionModel().selectFirst();
        filterZone.getSelectionModel().selectFirst();
        closePreviewCard();
        applyFilters();
    }

    private void applyFilters() {
        String query = searchInput.getText() == null ? "" : searchInput.getText().trim().toLowerCase();
        String cat = filterCategory.getValue();
        String status = filterStatus.getValue();
        String date = filterDate.getValue();
        String zone = filterZone.getValue();

        List<Signalement> filtered = allReports.stream().filter(r -> {
            boolean matchQuery = query.isEmpty()
                    || r.title.toLowerCase().contains(query)
                    || r.address.toLowerCase().contains(query)
                    || r.zone.toLowerCase().contains(query)
                    || r.id.toLowerCase().contains(query);
            boolean matchCat = cat == null || cat.equals("Voir toutes les catégories") || r.category.equals(cat);
            boolean matchStatus = status == null || status.equals("Tous les statuts") || r.statusLabel.equals(status);
            boolean matchDate = date == null || date.equals("Toutes les périodes") || matchesDateFilter(r.dateFilter, date);
            boolean matchZone = zone == null || zone.equals("Toutes les zones") || r.zone.equals(zone);
            return matchQuery && matchCat && matchStatus && matchDate && matchZone;
        }).collect(Collectors.toList());

        int count = filtered.size();
        resultCountLabel.setText(count + (count > 1 ? " signalements affichés" : " signalement affiché"));

        updateFilterChips(query, cat, status, date, zone);

        boolean isEmpty = filtered.isEmpty();
        mapEmptyOverlay.setVisible(isEmpty);
        mapEmptyOverlay.setManaged(isEmpty);

        if (selectedReport != null && !filtered.contains(selectedReport)) {
            closePreviewCard();
        }

        renderMarkers(filtered);
    }

    private boolean matchesDateFilter(String reportDate, String selectedDate) {
        if ("Aujourd'hui".equals(selectedDate)) return "Aujourd'hui".equals(reportDate);
        if ("7 derniers jours".equals(selectedDate))
            return "Aujourd'hui".equals(reportDate) || "7 derniers jours".equals(reportDate);
        return true;
    }

    private void updateFilterChips(String query, String cat, String status, String date, String zone) {
        activeFilterChips.getChildren().clear();
        if (!query.isEmpty()) {
            activeFilterChips.getChildren().add(createChip("Recherche : « " + query + " »  ✕", () -> searchInput.clear()));
        }
        if (cat != null && !cat.equals("Voir toutes les catégories")) {
            activeFilterChips.getChildren().add(createChip(cat + "  ✕", () -> filterCategory.getSelectionModel().selectFirst()));
        }
        if (status != null && !status.equals("Tous les statuts")) {
            activeFilterChips.getChildren().add(createChip(status + "  ✕", () -> filterStatus.getSelectionModel().selectFirst()));
        }
        if (date != null && !date.equals("Toutes les périodes")) {
            activeFilterChips.getChildren().add(createChip(date + "  ✕", () -> filterDate.getSelectionModel().selectFirst()));
        }
        if (zone != null && !zone.equals("Toutes les zones")) {
            activeFilterChips.getChildren().add(createChip(zone + "  ✕", () -> filterZone.getSelectionModel().selectFirst()));
        }
    }

    private Button createChip(String text, Runnable onRemove) {
        Button chip = new Button(text);
        chip.getStyleClass().add("filter-chip");
        chip.setOnAction(e -> onRemove.run());
        return chip;
    }

    private void renderMarkers(List<Signalement> reports) {
        markersLayer.getChildren().clear();

        for (Signalement r : reports) {
            boolean isSelected = selectedReport != null && selectedReport.id.equals(r.id);

            StackPane pin = new StackPane();
            pin.setLayoutX(r.x - 18);
            pin.setLayoutY(r.y - 18);
            pin.setPrefSize(36, 36);
            pin.setCursor(Cursor.HAND);

            if (isSelected) {
                Circle halo = new Circle(22, Color.web("#2878C8", 0.25));
                halo.setStroke(Color.web("#2878C8"));
                halo.setStrokeWidth(2);
                pin.getChildren().add(halo);
            }

            Circle circle = new Circle(15);
            String textColor = "#FFFFFF";
            switch (r.statusCode) {
                case "VALIDE":
                    circle.setFill(Color.web("#2878C8"));
                    circle.setStroke(Color.WHITE);
                    break;
                case "AFFECTE":
                    circle.setFill(Color.web("#142D4E"));
                    circle.setStroke(Color.WHITE);
                    break;
                case "INTERVENTION_PROGRAMMEE":
                    circle.setFill(Color.web("#FEF3C7"));
                    circle.setStroke(Color.web("#B45309"));
                    textColor = "#B45309";
                    break;
                case "EN_COURS_INTERVENTION":
                    circle.setFill(Color.web("#B45309"));
                    circle.setStroke(Color.WHITE);
                    break;
                case "RESOLU":
                default:
                    circle.setFill(Color.web("#20A69A"));
                    circle.setStroke(Color.WHITE);
                    break;
            }
            circle.setStrokeWidth(2.5);

            Label icon = new Label("!");
            icon.setStyle("-fx-text-fill: " + textColor + "; -fx-font-weight: bold; -fx-font-size: 13px;");

            pin.getChildren().addAll(circle, icon);

            Tooltip.install(pin, new Tooltip(r.title + " (" + r.statusLabel + ")"));

            pin.setOnMouseEntered(e -> {
                pin.setScaleX(1.12);
                pin.setScaleY(1.12);
            });
            pin.setOnMouseExited(e -> {
                pin.setScaleX(1.0);
                pin.setScaleY(1.0);
            });
            pin.setOnMouseClicked(e -> {
                selectedReport = r;
                showPreviewCard(r);
                renderMarkers(reports);
            });

            markersLayer.getChildren().add(pin);
        }
    }

    private void showPreviewCard(Signalement r) {
        desktopPreviewCard.getChildren().clear();

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label catBadge = new Label(r.category);
        catBadge.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 6; " +
                "-fx-background-radius: 6; -fx-padding: 3 8 3 8; -fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #142D4E;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("btn-icon-ghost");
        closeBtn.setOnAction(e -> {
            closePreviewCard();
            applyFilters();
        });

        topRow.getChildren().addAll(catBadge, spacer, closeBtn);

        Label statusBadge = new Label(r.statusLabel);
        statusBadge.setStyle(getStatusBadgeStyle(r.statusCode));

        Label title = new Label(r.title);
        title.getStyleClass().add("card-title");
        title.setWrapText(true);

        Label refAndDate = new Label("Réf. " + r.id + "  •  " + r.dateText);
        refAndDate.getStyleClass().add("caption-muted");

        Label location = new Label("📍 " + r.address + " (" + r.zone + ")");
        location.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #142D4E;");
        location.setWrapText(true);

        Label desc = new Label(r.description);
        desc.getStyleClass().add("body-md");
        desc.setWrapText(true);

        Button detailBtn = new Button("Consulter la fiche publique →");
        detailBtn.getStyleClass().add("btn-primary");
        detailBtn.setMaxWidth(Double.MAX_VALUE);
        detailBtn.setOnAction(e -> showToast("Aperçu prototype : ouverture de la fiche " + r.id + " (" + r.title + ")."));

        desktopPreviewCard.getChildren().addAll(topRow, statusBadge, title, refAndDate, location, desc, detailBtn);
        desktopPreviewCard.setVisible(true);
        desktopPreviewCard.setManaged(true);
    }

    private void closePreviewCard() {
        selectedReport = null;
        desktopPreviewCard.setVisible(false);
        desktopPreviewCard.setManaged(false);
    }

    private String getStatusBadgeStyle(String code) {
        String base = "-fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 3 10 3 10; -fx-font-size: 11px; -fx-font-weight: bold; ";
        switch (code) {
            case "VALIDE":
                return base + "-fx-background-color: #EAF1FF; -fx-border-color: #C7D2FE; -fx-text-fill: #2878C8;";
            case "AFFECTE":
                return base + "-fx-background-color: #EBF1FF; -fx-border-color: #CBD5E1; -fx-text-fill: #142D4E;";
            case "INTERVENTION_PROGRAMMEE":
            case "EN_COURS_INTERVENTION":
                return base + "-fx-background-color: #FEF3C7; -fx-border-color: #FDE68A; -fx-text-fill: #B45309;";
            case "RESOLU":
            default:
                return base + "-fx-background-color: #DCFCE7; -fx-border-color: #BBF7D0; -fx-text-fill: #15803D;";
        }
    }

    @FXML
    public void handleZoomIn() {
        if (zoomScale < 1.6) {
            zoomScale = Math.min(1.6, zoomScale + 0.15);
            updateZoom();
        }
    }

    @FXML
    public void handleZoomOut() {
        if (zoomScale > 0.7) {
            zoomScale = Math.max(0.7, zoomScale - 0.15);
            updateZoom();
        }
    }

    private void updateZoom() {
        mapZoomGroup.setScaleX(zoomScale);
        mapZoomGroup.setScaleY(zoomScale);
        zoomLevelLabel.setText(Math.round(zoomScale * 100) + "%");
    }

    @FXML
    public void handleLocate() {
        zoomScale = 1.0;
        updateZoom();
        showToast("Carte recentrée sur le territoire municipal (aperçu de démonstration).");
    }

    @FXML
    public void handleStateNormal() {
        setMapState("normal");
    }

    @FXML
    public void handleStateLoading() {
        setMapState("loading");
    }

    @FXML
    public void handleStateError() {
        setMapState("error");
    }

    private void setMapState(String state) {
        mapLoadingOverlay.setVisible("loading".equals(state));
        mapLoadingOverlay.setManaged("loading".equals(state));

        mapErrorOverlay.setVisible("error".equals(state));
        mapErrorOverlay.setManaged("error".equals(state));

        updateStateButtonStyle(btnStateNormal, "normal".equals(state));
        updateStateButtonStyle(btnStateLoading, "loading".equals(state));
        updateStateButtonStyle(btnStateError, "error".equals(state));
    }

    private void updateStateButtonStyle(Button btn, boolean active) {
        btn.getStyleClass().removeAll("state-btn", "state-btn-active");
        btn.getStyleClass().add(active ? "state-btn-active" : "state-btn");
    }

    @FXML
    public void handleNavMap() {
        closeToast();
    }

    @FXML
    public void handleNavReport() {
        showToast("Navigation prototype : ouverture du formulaire « Signaler un problème ».");
    }

    @FXML
    public void handleNavTrack() {
        showToast("Navigation prototype : ouverture de l'écran « Suivre un signalement ».");
    }

    @FXML
    public void handleNavLogin() {
        showToast("Navigation prototype : ouverture de la page « Se connecter ».");
    }

    @FXML
    public void handleCloseToast() {
        closeToast();
    }

    private void showToast(String message) {
        toastMessage.setText(message);
        toastContainer.setVisible(true);
        toastContainer.setManaged(true);
    }

    private void closeToast() {
        toastContainer.setVisible(false);
        toastContainer.setManaged(false);
    }
}