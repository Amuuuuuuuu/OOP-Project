package dao.interfaces;

import model.signalement.Confirmation;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Persistance des confirmations citoyennes d'un signalement. */
public interface ConfirmationDAO {

    Optional<Confirmation> findById(long confirmationId) throws SQLException;

    List<Confirmation> findBySignalementId(long signalementId) throws SQLException;

    Optional<Confirmation> findActiveBySignalementIdAndCitoyenId(
            long signalementId, long citoyenId) throws SQLException;

    /**
     * Crée une confirmation active par défaut.
     * uq_confirmation_active interdit plusieurs confirmations actives
     * pour le même couple signalement/citoyen.
     */
    long insert(Confirmation confirmation) throws SQLException;

    /** Active ou désactive une confirmation sans supprimer son historique. */
    void updateActiveStatus(long confirmationId, boolean active) throws SQLException;
}
