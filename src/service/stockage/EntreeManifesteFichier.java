package service.stockage;

import model.enums.TypeFichier;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Entrée immuable du manifeste. Les clés sont des chemins relatifs générés
 * par le stockage, jamais des chemins transmis par le client.
 */
public record EntreeManifesteFichier(
        String nomOriginal,
        TypeFichier type,
        String cleTemporaire,
        String cleFinale,
        long tailleOctets,
        String empreinteSha256) {

    public EntreeManifesteFichier {
        if (nomOriginal == null || nomOriginal.isBlank()
                || nomOriginal.contains("/") || nomOriginal.contains("\\\\")) {
            throw new IllegalArgumentException("Nom original invalide.");
        }
        Objects.requireNonNull(type, "Le type du fichier est obligatoire.");
        validerCle(cleTemporaire, "Clé temporaire");
        validerCle(cleFinale, "Clé finale");
        if (tailleOctets <= 0) {
            throw new IllegalArgumentException("La taille du fichier doit être positive.");
        }
        if (empreinteSha256 == null || !empreinteSha256.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("L'empreinte SHA-256 doit contenir 64 caractères hexadécimaux.");
        }
    }

    private static void validerCle(String cle, String libelle) {
        if (cle == null || cle.isBlank()) {
            throw new IllegalArgumentException(libelle + " obligatoire.");
        }
        Path path = Path.of(cle);
        if (path.isAbsolute() || path.normalize().startsWith("..")
                || cle.indexOf('\\\\') >= 0 || cle.contains(":")) {
            throw new IllegalArgumentException(libelle + " invalide.");
        }
    }
}
