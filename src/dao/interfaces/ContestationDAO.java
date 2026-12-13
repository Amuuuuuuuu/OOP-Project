package dao.interfaces;

import model.enums.StatutContestation;
import model.signalement.Contestation;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Persistance des contestations déposées par les citoyens. */
public interface ContestationDAO {

    Optional<Contestation> findById(long contestationId) throws SQLException;

    List<Contestation> findBySignalementId(long signalementId) throws SQLException;

    List<Contestation> findPending() throws SQLException;

    Optional<Contestation> findPendingBySignalementIdAndCitoyenId(
            long signalementId, long citoyenId) throws SQLException;

    /** Une seule contestation EN_ATTENTE par citoyen et signalement est permise. */
    long insert(Contestation contestation) throws SQLException;

    /**
     * Enregistre une décision définitive. nouveauStatut doit être ACCEPTEE
     * ou REJETEE. Décision, administrateur, date et statut sont mis à jour
     * ensemble; le Service vérifie les droits et l'état EN_ATTENTE.
     */
    void recordDecision(
            long contestationId,
            StatutContestation nouveauStatut,
            String decision,
            long administrateurId,
            LocalDateTime dateDecision
    ) throws SQLException;
}
