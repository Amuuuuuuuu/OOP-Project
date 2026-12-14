package view.centreDeNotifications.java;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/**
 * Vue JavaFX qui affiche le HTML original dans un WebView.
 * Le fichier HTML n'est pas modifié.
 */
public class centreDeNotifications extends BorderPane {

    private final WebView webView;
    private final WebEngine webEngine;

    public centreDeNotifications() {
        webView = new WebView();
        webEngine = webView.getEngine();

        // Active le JavaScript utilisé par l'interface HTML.
        webEngine.setJavaScriptEnabled(true);

        setCenter(webView);
        setPrefSize(1200, 800);

        loadHtml();
    }

    private void loadHtml() {
        Path htmlPath = Path.of(
            "src", "view", "centreDeNotifications", "resources", "centreDeNotifications.html"
        );

        // Cas 1 : lancement depuis la racine du projet.
        if (Files.isRegularFile(htmlPath)) {
            webEngine.load(htmlPath.toAbsolutePath().toUri().toString());
            return;
        }

        // Cas 2 : HTML copié dans les ressources du classpath par Maven.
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
