package view.mesSignalements.java;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.scene.web.WebView;
import javafx.scene.layout.BorderPane;

/**
 * Vue JavaFX affichant l'interface HTML « Mes signalements ».
 *
 * Cette classe est une vue intégrable dans une Scene existante.
 * Elle ne crée pas de nouvelle Application.
 */
public class mesSignalements extends BorderPane {

    public mesSignalements() {
        WebView webView = new WebView();

        // Autorise l'exécution du JavaScript présent dans le fichier HTML.
        webView.getEngine().setJavaScriptEnabled(true);

        // Le dossier src/view/... est conservé tel quel dans ton projet.
        Path htmlPath = Path.of(
            System.getProperty("user.dir"),
            "src", "view", "mesSignalements", "resources",
            "mesSignalements.html"
        );

        if (!Files.isRegularFile(htmlPath)) {
            throw new IllegalStateException(
                "Fichier HTML introuvable : " + htmlPath.toAbsolutePath()
            );
        }

        webView.getEngine().load(htmlPath.toUri().toString());

        setCenter(webView);
    }
}
