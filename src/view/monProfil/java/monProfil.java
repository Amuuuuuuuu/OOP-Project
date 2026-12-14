package view.monProfil.java;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/**
 * Interface JavaFX "Mon profil" intégrée depuis le fichier HTML.
 *
 * À intégrer dans l'application JavaFX existante :
 *     MonProfil page = new MonProfil();
 *     scene.setRoot(page); // ou container.setCenter(page);
 */
public class monProfil extends BorderPane {

    private final WebView webView;
    private final WebEngine webEngine;

    public monProfil() {
        webView = new WebView();
        webEngine = webView.getEngine();

        setCenter(webView);
        setPrefSize(1200, 800);

        loadHtml();
    }

    private void loadHtml() {
        // Chemin correspondant exactement à l'arborescence demandée.
        Path htmlPath = Path.of(
            "src", "view", "monProfil", "resources", "monProfil.html"
        );

        if (Files.exists(htmlPath)) {
            webEngine.load(htmlPath.toAbsolutePath().toUri().toString());
            return;
        }

        // Solution de secours si le HTML est placé dans le classpath.
        var resource = getClass().getResource("/view/monProfil/resources/monProfil.html");
        if (resource != null) {
            webEngine.load(resource.toExternalForm());
            return;
        }

        throw new IllegalStateException(
            "Fichier introuvable : " + htmlPath.toAbsolutePath()
        );
    }

    public WebView getWebView() {
        return webView;
    }

    public WebEngine getWebEngine() {
        return webEngine;
    }
}
