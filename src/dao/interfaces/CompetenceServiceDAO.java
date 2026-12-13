package dao.interfaces;

import model.intervention.CompetenceService;
import model.enums.TypeProbleme;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrat de persistance des compétences prises en charge par un service.
 *
 * Chaque compétence appartient à un seul service et un service ne peut pas
 * déclarer deux fois le même TypeProbleme, conformément à
 * uq_competence_service_type (id_service, type_probleme).
 */
public interface CompetenceServiceDAO {

    Optional<CompetenceService> findById(long competenceId) throws SQLException;

    /**
     * Retourne les compétences d'un service.
     * Le service associé de chaque compétence doit être renseigné lors
     * de l'hydratation.
     */
    List<CompetenceService> findByServiceId(long serviceId) throws SQLException;

    /**
     * Recherche la compétence correspondant à un type de problème précis
     * pour un service donné.
     */
    Optional<CompetenceService> findByServiceIdAndTypeProbleme(
            long serviceId,
            TypeProbleme typeProbleme
    ) throws SQLException;

    /**
     * Insère une compétence et retourne son identifiant généré.
     * Le service doit déjà exister. Une compétence en doublon pour le même
     * service doit être refusée par la contrainte UNIQUE SQL.
     */
    long insert(CompetenceService competence) throws SQLException;

    /**
     * Met à jour uniquement la description de la compétence.
     * Le service propriétaire et le TypeProbleme restent inchangés.
     */
    void updateDescription(long competenceId, String description) throws SQLException;

    /**
     * Supprime une compétence par son identifiant.
     * Les éventuelles règles métier d'utilisation de cette compétence
     * doivent être vérifiées par le Service avant l'appel.
     */
    void delete(long competenceId) throws SQLException;
}
