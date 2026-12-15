package dao.interfaces;

import model.intervention.Intervention;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrat de persistance des interventions.
 * Les implémentations utilisées dans une transaction partagent la Connection
 * fournie par le Service et ne la ferment pas.
 */
public interface InterventionDAO {

    Optional<Intervention> findById(long id) throws SQLException;

    /** Charge et verrouille l'intervention dans la transaction courante. */
    Optional<Intervention> findByIdForUpdate(long id) throws SQLException;

    /**
     * Retourne les interventions d'un signalement, ordonnées par
     * date_programmation puis id_intervention.
     */
    List<Intervention> findBySignalementId(long signalementId) throws SQLException;

    /**
     * Insère une intervention liée à une Affectation existante.
     * L'implémentation doit renseigner ensemble id_affectation et
     * id_signalement à partir de l'affectation, afin de respecter la clé
     * étrangère composite du schéma.
     *
     * @return identifiant SQL généré
     */
    long insert(Intervention intervention) throws SQLException;

    /**
     * Met à jour les données modifiables de l'intervention.
     * L'affectation d'origine et le signalement associé sont immuables.
     *
     * Les règles métier de transition de statut restent vérifiées par le
     * Service/Model. Si la modification entraîne une synchronisation du
     * statut agrégé du Signalement, les deux mises à jour doivent partager
     * la même transaction JDBC.
     */
    void update(Intervention intervention) throws SQLException;
}
