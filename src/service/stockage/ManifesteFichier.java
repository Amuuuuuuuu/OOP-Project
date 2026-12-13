package service.stockage;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Snapshot immuable et validé d'une tentative de stockage de pièces jointes. */
public record ManifesteFichier(
        UUID idOperation,
        UUID idTentative,
        String proprietaire,
        EtatManifesteFichier etat,
        Instant creeLe,
        Instant heartbeatLe,
        Instant leaseExpireLe,
        List<EntreeManifesteFichier> fichiers) {

    public ManifesteFichier {
        Objects.requireNonNull(idOperation, "idOperation obligatoire.");
        Objects.requireNonNull(idTentative, "idTentative obligatoire.");
        if (proprietaire == null || proprietaire.isBlank()) {
            throw new IllegalArgumentException("Le propriétaire de la tentative est obligatoire.");
        }
        Objects.requireNonNull(etat, "L'état du manifeste est obligatoire.");
        Objects.requireNonNull(creeLe, "La date de création est obligatoire.");
        Objects.requireNonNull(heartbeatLe, "La date du heartbeat est obligatoire.");
        Objects.requireNonNull(leaseExpireLe, "La date d'expiration de lease est obligatoire.");
        if (heartbeatLe.isBefore(creeLe) || leaseExpireLe.isBefore(heartbeatLe)) {
            throw new IllegalArgumentException("Dates du manifeste incohérentes.");
        }
        fichiers = List.copyOf(Objects.requireNonNull(fichiers, "La liste des fichiers est obligatoire."));
        if (fichiers.isEmpty() && etat != EtatManifesteFichier.PREPARATION_EN_COURS) {
            throw new IllegalArgumentException(
                    "Seul un manifeste en préparation peut être temporairement vide.");
        }
        if (fichiers.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Le manifeste contient une entrée nulle.");
        }
        if (etat != EtatManifesteFichier.PREPARATION_EN_COURS
                && fichiers.stream().anyMatch(fichier -> fichier.tailleOctets() == 0)) {
            throw new IllegalArgumentException(
                    "Les entrées provisoires ne sont autorisées que pendant la préparation.");
        }
    }

    public boolean leaseActive(Instant instant) {
        Objects.requireNonNull(instant, "L'instant de vérification est obligatoire.");
        return leaseExpireLe.isAfter(instant);
    }
}
