package tn.civitrack;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import tn.civitrack.backend.CiviTrackHttpServer;
import tn.civitrack.config.AppConfig;
import tn.civitrack.dao.DatabaseConnection;
import tn.civitrack.views.shared.AppShellController;

public class CiviTrackApplication extends Application {
    private static final List<String> BUNDLED_FONTS = List.of(
        "/fonts/Lato-Regular.ttf",
        "/fonts/Lato-Bold.ttf",
        "/fonts/RedHatDisplay-Medium.ttf",
        "/fonts/RedHatDisplay-SemiBold.ttf",
        "/fonts/RedHatDisplay-Bold.ttf",
        "/fonts/RedHatMono-Medium.ttf",
        "/fonts/RedHatMono-Bold.ttf",
        "/fonts/MaterialSymbolsOutlined.ttf"
    );

    private AppShellController shellController;
    private CiviTrackHttpServer embeddedHttpServer;

    @Override
    public void start(Stage stage) throws Exception {
        try {
            DatabaseConnection.initialize();
        } catch (SQLException ex) {
            throw new IllegalStateException(
                "Impossible d'initialiser la base de données CiviTrack : " + ex.getMessage(),
                ex
            );
        }
        embeddedHttpServer = new CiviTrackHttpServer(AppConfig.getBackendPort());
        embeddedHttpServer.start();

        loadBundledFonts();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/shared/AppShell.fxml"));
        Parent root = loader.load();
        this.shellController = loader.getController();

        Scene scene = new Scene(root, 1360, 840);
        scene.getStylesheets().addAll(
            getClass().getResource("/css/tokens.css").toExternalForm(),
            getClass().getResource("/css/civitrack.css").toExternalForm()
        );
        if (shellController != null) {
            shellController.bindResponsiveScene(scene);
        }

        try (InputStream logoStream = getClass().getResourceAsStream("/images/civitrack-logo.png")) {
            if (logoStream != null) {
                stage.getIcons().add(new Image(logoStream));
            }
        }

        stage.setTitle("CiviTrack — Signalement Urbain & Interventions");
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (shellController != null) {
            shellController.shutdown();
        }
        if (embeddedHttpServer != null) {
            embeddedHttpServer.stop();
            embeddedHttpServer = null;
        }
    }

    private void loadBundledFonts() {
        for (String path : BUNDLED_FONTS) {
            try (InputStream is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    Font.loadFont(is, 14);
                }
            } catch (Exception ignored) {
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
