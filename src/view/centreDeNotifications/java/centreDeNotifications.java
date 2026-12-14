package view.centreDeNotifications.java;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/**
 * Composant JavaFX pour le centre de notifications CiviTrack.
 * Le fichier HTML original est affiché dans un WebView.
 */
public class centreDeNotifications extends BorderPane {

    private final WebView webView;
    private final WebEngine webEngine;

    public centreDeNotifications() {
        webView = new WebView();
        webEngine = webView.getEngine();

        setCenter(webView);
        setPrefSize(1200, 800);

        loadHtml();
    }

    private void loadHtml() {
        Path htmlPath = Path.of(
            "src", "view", "centreDeNotifications", "resources",
            "centreDeNotifications.html"
        );

        if (Files.exists(htmlPath)) {
            webEngine.load(htmlPath.toAbsolutePath().toUri().toString());
            return;
        }

        var resource = getClass().getResource(
            "/view/centreDeNotifications/resources/centreDeNotifications.html"
        );

        if (resource != null) {
            webEngine.load(resource.toExternalForm());
            return;
        }

        throw new IllegalStateException(
            "Fichier HTML introuvable : " + htmlPath.toAbsolutePath()
        );
    }

    public WebView getWebView() {
        return webView;
    }

    public WebEngine getWebEngine() {
        return webEngine;
    }
}
