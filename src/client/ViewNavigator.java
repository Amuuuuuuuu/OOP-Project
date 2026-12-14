package client;

import client.controller.LoginController;
import client.controller.RegisterController;
import client.http.AuthApi;
import client.session.SessionManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Passe d'un écran à l'autre dans la même fenêtre.
 *
 * Il n'y a qu'une seule "scène" (le contenu de la fenêtre) :
 * pour changer d'écran, on remplace simplement sa racine par le nouvel écran FXML.
 */
public final class ViewNavigator {
    private final Stage stage;
    private final Scene scene;
    private final AuthApi authApi;
    private final SessionManager sessionManager;

    public ViewNavigator(Stage stage, AuthApi authApi, SessionManager sessionManager) {
        this.stage = Objects.requireNonNull(stage);
        this.authApi = Objects.requireNonNull(authApi);
        this.sessionManager = Objects.requireNonNull(sessionManager);

        // Scène vide au départ ; showLogin() / showRegister() la remplissent
        this.scene = new Scene(new StackPane(), 1280, 860);
        stage.setScene(scene);
    }

    /** Affiche l'écran de connexion. */
    public void showLogin() {
        FXMLLoader loader = loadView("/client/views/login-view.fxml");
        LoginController controller = loader.getController();
        controller.configure(authApi, sessionManager);
        controller.setNavigator(this);
        stage.setTitle("CiviTrack | Connexion");
    }

    /** Affiche l'écran d'inscription citoyen. */
    public void showRegister() {
        FXMLLoader loader = loadView("/client/views/register-view.fxml");
        RegisterController controller = loader.getController();
        controller.setNavigator(this);
        stage.setTitle("CiviTrack | Inscription");
    }

    /** Charge un fichier FXML et le met dans la fenêtre. */
    private FXMLLoader loadView(String path) {
        FXMLLoader loader = new FXMLLoader(ViewNavigator.class.getResource(path));
        try {
            scene.setRoot(loader.load());
        } catch (IOException error) {
            throw new UncheckedIOException("Impossible de charger l'écran " + path, error);
        }
        return loader;
    }
}
