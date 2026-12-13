package client;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * JavaFX entry point for the CiviTrack desktop client.
 *
 * The client communicates with the backend through HTTP only.
 * It must never access DAOs, JDBC, or internal service classes.
 */
public final class CiviTrackApplication extends Application {

    @Override
    public void start(Stage stage) {
        Label title = new Label("CiviTrack");
        title.setStyle("-fx-font-size: 30px; -fx-font-weight: bold;");

        Label subtitle = new Label("Plateforme de suivi des signalements citoyens");
        subtitle.setStyle("-fx-font-size: 14px;");

        Label state = new Label("Client JavaFX initialisé");
        state.setStyle("-fx-text-fill: #287a4b; -fx-font-size: 12px;");

        VBox root = new VBox(12, title, subtitle, state);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(32));
        root.setStyle("-fx-background-color: #f4f6f8;");

        stage.setTitle("CiviTrack");
        stage.setMinWidth(720);
        stage.setMinHeight(480);
        stage.setScene(new Scene(root, 960, 640));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
