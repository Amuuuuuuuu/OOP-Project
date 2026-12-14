
package view.detailsMesSignalements.java;

import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebView;

import java.nio.file.Paths;

public class detailsDuSignalement extends BorderPane {

    public detailsDuSignalement() {

        WebView webView = new WebView();

        String htmlPath = Paths.get(
            "src",
            "view",
            "detailsMesSignalements",
            "resources",
            "detailsDuSignalement.html"
        ).toAbsolutePath().toUri().toString();

        webView.getEngine().load(htmlPath);

        setCenter(webView);
    }
}
