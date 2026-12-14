package client;

import client.http.ApiClient;
import client.http.AuthApi;
import client.session.SessionManager;
import javafx.application.Application;
import javafx.stage.Stage;

/** JavaFX entry point for the CiviTrack desktop client. */
public final class CiviTrackApplication extends Application {
    private final SessionManager sessionManager = new SessionManager();

    @Override
    public void start(Stage stage) {
        ApiClient apiClient = new ApiClient();
        AuthApi authApi = new AuthApi(apiClient);

        // Le navigateur s'occupe d'afficher les écrans (connexion, inscription...)
        ViewNavigator navigator = new ViewNavigator(stage, authApi, sessionManager);
        navigator.showLogin();

        stage.setMinWidth(1000);
        stage.setMinHeight(700);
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
