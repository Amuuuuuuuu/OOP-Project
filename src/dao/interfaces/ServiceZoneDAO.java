package dao.interfaces;

import model.geographie.ZoneGeographique;

import java.sql.SQLException;
import java.util.List;

/**
 * Contrat de persistance de l'association plusieurs-à-plusieurs
 * entre les services municipaux et les zones géographiques.
 *
 * L'association est stockée dans service_zone. Cette table ne possède
 * pas d'identifiant propre : sa clé primaire est (id_service, id_zone).
 */
public interface ServiceZoneDAO {

    /**
     * Retourne les zones couvertes par un service.
     */
    List<ZoneGeographique> findZonesByServiceId(long serviceId) throws SQLException;

    /**
     * Retourne les identifiants des services couvrant une zone.
     */
    List<Long> findServiceIdsByZoneId(long zoneId) throws SQLException;

    /**
     * Ajoute une association service-zone.
     * Les deux entités doivent exister. Une association déjà présente
     * est refusée par la clé primaire composite SQL.
     */
    void addZoneToService(long serviceId, long zoneId) throws SQLException;

    /**
     * Supprime uniquement l'association indiquée, sans supprimer
     * le service ni la zone géographique.
     */
    void removeZoneFromService(long serviceId, long zoneId) throws SQLException;
}
