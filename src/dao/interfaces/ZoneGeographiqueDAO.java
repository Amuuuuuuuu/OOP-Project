package dao.interfaces;

import model.geographie.ZoneGeographique;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrat de persistance et de recherche spatiale des zones géographiques. */
public interface ZoneGeographiqueDAO {

    Optional<ZoneGeographique> findById(long id) throws SQLException;

    List<ZoneGeographique> findChildren(long parentZoneId) throws SQLException;

    /**
     * Recherche une zone contenant le point géographique fourni.
     *
     * Les coordonnées reçues sont en degrés WGS 84 (SRID 4326).
     * L'implémentation doit respecter l'ordre longitude/latitude attendu
     * pour un point WKT explicite, par exemple avec axis-order=long-lat
     * lors de la construction de la géométrie MySQL.
     *
     * @param latitude latitude comprise entre -90 et 90
     * @param longitude longitude comprise entre -180 et 180
     */
    Optional<ZoneGeographique> findContainingPoint(
            BigDecimal latitude,
            BigDecimal longitude
    ) throws SQLException;

    /** Vérifie qu'un point appartient strictement à la géométrie d'une zone (ST_Contains). */
    boolean contientPoint(long zoneId, BigDecimal latitude, BigDecimal longitude) throws SQLException;

    long insert(ZoneGeographique zone) throws SQLException;

    void update(ZoneGeographique zone) throws SQLException;
}
