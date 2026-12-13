package service.stockage;

import model.enums.TypeFichier;

import java.io.InputStream;
import java.util.Objects;

/**
 * Flux fourni par la couche Backend après réception de l'upload.
 * Le nom est une information d'affichage uniquement, jamais un chemin disque.
 */
public record FichierEntrant(String nomOriginal, TypeFichier type, InputStream contenu) {
    public FichierEntrant {
        if (nomOriginal == null || nomOriginal.isBlank()) {
            throw new IllegalArgumentException("Le nom original du fichier est obligatoire.");
        }
        if (nomOriginal.contains("/") || nomOriginal.contains("\\\\")
                || nomOriginal.equals(".") || nomOriginal.equals("..")) {
            throw new IllegalArgumentException("Le nom original ne doit pas contenir de chemin.");
        }
        Objects.requireNonNull(type, "Le type du fichier est obligatoire.");
        Objects.requireNonNull(contenu, "Le contenu du fichier est obligatoire.");
    }
}
