package service.stockage;

import java.util.UUID;

/**
 * Verrou local détenu pendant toute la durée d'une tentative de stockage.
 * Doit être fermé par le même thread qui l'a acquis.
 */
public interface VerrouTentative extends AutoCloseable {
    UUID idTentative();

    @Override
    void close();
}
