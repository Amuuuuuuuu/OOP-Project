package dao.interfaces;

import model.enums.StatutSignalement;
import model.signalement.Signalement;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contrat de persistance des signalements.
 * Les transitions de statut et leur historique doivent être coordonnées
 * par le Service dans une même transaction.
 */
public interface SignalementDAO {

    Optional<Signalement> findById(long id) throws SQLException;

    Optional<Signalement> findByReference(String reference) throws SQLException;

    Optional<Signalement> findByOperationId(UUID operationId) throws SQLException;

    List<Signalement> findByStatut(StatutSignalement statut) throws SQLException;

    long insert(Signalement signalement) throws SQLException;

    void updateDetails(Signalement signalement) throws SQLException;
}
