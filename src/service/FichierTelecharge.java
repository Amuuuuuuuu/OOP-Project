package service;

import model.enums.TypeFichier;

import java.io.InputStream;
import java.util.Objects;

/** Contenu privé prêt à être transmis par la couche Backend. */
public record FichierTelecharge(String nomOriginal, TypeFichier type, InputStream contenu) {
    public FichierTelecharge {
        if (nomOriginal == null || nomOriginal.isBlank()) {
            throw new IllegalArgumentException("Nom de fichier invalide.");
        }
        Objects.requireNonNull(type, "Type de fichier obligatoire.");
        Objects.requireNonNull(contenu, "Flux de fichier obligatoire.");
    }
}
