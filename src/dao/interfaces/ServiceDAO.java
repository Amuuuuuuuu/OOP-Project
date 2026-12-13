package dao.interfaces;

import model.intervention.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrat de persistance des services municipaux.
 *
 * Ce DAO gère les colonnes de la table service uniquement.
 * Les collections competences et zonesCouvertes ne sont pas persistées
 * automatiquement par insert() ou update() : elles relèvent de contrats DAO
 * dédiés aux tables competence_service et service_zone.
 */
public interface ServiceDAO {

    Optional<Service> findById(long id) throws SQLException;

    List<Service> findAllActive() throws SQLException;

    /**
     * Insère les données scalaires du service et retourne son identifiant.
     * Les compétences et zones associées ne sont pas insérées en cascade.
     */
    long insert(Service service) throws SQLException;

    /**
     * Met à jour les colonnes scalaires du service.
     * Les associations de compétences et de zones sont gérées séparément.
     */
    void update(Service service) throws SQLException;

    void updateActiveStatus(long serviceId, boolean actif) throws SQLException;
}
