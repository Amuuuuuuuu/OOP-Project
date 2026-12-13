package dao.interfaces;

import model.enums.StatutSignalement;
import model.signalement.Signalement;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contrat de persistance des signalements.
 *
 * Les opérations qui modifient le statut doivent être coordonnées avec
 * HistoriqueStatutDAO par le Service dans une même transaction JDBC.
 * Les implémentations utilisées dans une transaction partagent la même
 * Connection et ne la ferment pas.
 */
public interface SignalementDAO {

    Optional<Signalement> findById(long id) throws SQLException;

    Optional<Signalement> findByReference(String reference) throws SQLException;

    Optional<Signalement> findByOperationId(UUID operationId) throws SQLException;

    List<Signalement> findByStatut(StatutSignalement statut) throws SQLException;

    /**
     * Insère un signalement sans enregistrer le code de suivi en clair.
     *
     * @param signalement données métier du signalement
     * @param codeSuiviHash empreinte SHA-256 hexadécimale du code normalisé,
     *                      ou null lorsqu'aucune empreinte ne doit être stockée
     * @return identifiant SQL généré
     *
     * L'insertion et la création du premier HistoriqueStatut doivent être
     * exécutées dans la même transaction par le Service.
     */
    long insert(Signalement signalement, String codeSuiviHash) throws SQLException;

    /**
     * Met à jour les détails modifiables du signalement, sans modifier son
     * statut ni son signalement original. Les transitions de statut sont
     * réservées aux opérations métier dédiées et doivent être historisées.
     */
    void updateDetails(Signalement signalement) throws SQLException;

    /**
     * Enregistre l'association à un signalement original et le statut DOUBLON.
     * Le Service doit valider la transition et insérer l'HistoriqueStatut
     * correspondant dans la même transaction JDBC.
     */
    void markAsDuplicate(long signalementId, long originalSignalementId) throws SQLException;
}
