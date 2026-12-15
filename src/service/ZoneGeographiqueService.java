package service;

import dao.interfaces.ZoneGeographiqueDAO;
import model.geographie.ZoneGeographique;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/** Résout la zone à partir du point WGS 84, avec validation du choix manuel. */
public final class ZoneGeographiqueService {
    private final ZoneGeographiqueDAO zoneDAO;

    public ZoneGeographiqueService(ZoneGeographiqueDAO zoneDAO) {
        this.zoneDAO = Objects.requireNonNull(zoneDAO, "Le DAO des zones est obligatoire.");
    }

    public ZoneGeographique determinerZone(
            BigDecimal latitude, BigDecimal longitude, Long idZoneManuelle) throws SQLException {
        validerCoordonnees(latitude, longitude);

        Optional<ZoneGeographique> automatique =
                zoneDAO.findContainingPoint(latitude, longitude);
        if (automatique.isPresent()) {
            return automatique.get();
        }

        if (idZoneManuelle == null) {
            throw new SelectionZoneRequiseException(
                    "Aucune zone ne couvre automatiquement ce point. Une sélection manuelle est requise.");
        }
        if (idZoneManuelle <= 0) {
            throw new IllegalArgumentException("Identifiant de zone manuelle invalide.");
        }

        ZoneGeographique choisie = zoneDAO.findById(idZoneManuelle)
                .orElseThrow(() -> new IllegalArgumentException("La zone sélectionnée n'existe pas."));
        if (!zoneDAO.contientPoint(idZoneManuelle, latitude, longitude)) {
            throw new IllegalArgumentException(
                    "La zone sélectionnée ne contient pas les coordonnées du signalement.");
        }
        return choisie;
    }

    private static void validerCoordonnees(BigDecimal latitude, BigDecimal longitude) {
        if (latitude == null || longitude == null
                || latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0
                || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new IllegalArgumentException("Coordonnées WGS 84 invalides.");
        }
    }
}
