package client;

import client.controller.LoginController;
import client.http.ApiClient;
import client.http.AuthApi;
import client.session.SessionManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/** JavaFX entry point for the CiviTrack desktop client. */
public final class CiviTrackApplication extends Application {
    private final SessionManager sessionManager = new SessionManager();

    @Override
    public void start(Stage stage) throws IOException {
        ApiClient apiClient = new ApiClient();
        AuthApi authApi = new AuthApi(apiClient);

        FXMLLoader loader = new FXMLLoader(
                CiviTrackApplication.class.getResource("/client/views/login-view.fxml"));
        Parent root = loader.load();

        LoginController controller = loader.getController();
        controller.configure(authApi, sessionManager);

        stage.setTitle("CiviTrack | Connexion");
        stage.setMinWidth(1000);
        stage.setMinHeight(700);
        stage.setScene(new Scene(root, 1280, 860));
        stage.show();
    }

    @Override
    public void stop() {
        sessionManager.clear();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
