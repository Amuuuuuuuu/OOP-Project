package dao.interfaces;

import model.enums.StatutSignalement;
import model.signalement.Signalement;

import java.sql.SQLException;
import java.time.LocalDateTime;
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

    /** Charge un signalement en verrouillant sa ligne jusqu'à la fin de la transaction. */
    Optional<Signalement> findByIdForUpdate(long id) throws SQLException;

    Optional<Signalement> findByReference(String reference) throws SQLException;

    /**
     * Retourne uniquement l'empreinte SHA-256 stockée pour un signalement anonyme.
     * Le Service calcule l'empreinte du code fourni puis effectue la comparaison
     * en temps constant (par exemple avec MessageDigest.isEqual).
     * Aucun code de suivi en clair ne doit être transmis à cette couche.
     */
    Optional<String> findTrackingCodeHashByReference(String reference) throws SQLException;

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
     * Met à jour le statut d'un signalement pour une transition ordinaire.
     *
     * Le Service doit avoir validé la transition métier et les autorisations,
     * puis appeler cette méthode dans la même transaction JDBC que
     * HistoriqueStatutDAO.insert(). Le statut DOUBLON est exclu : il doit
     * passer par markAsDuplicate() afin de renseigner aussi le signalement
     * original requis par la contrainte SQL.
     *
     * @param signalementId identifiant du signalement
     * @param nouveauStatut nouveau statut, différent de DOUBLON
     * @param dateDecision date de décision à persister, éventuellement null
     */
    void updateStatus(
        long signalementId,
        StatutSignalement nouveauStatut,
        LocalDateTime dateDecision
    ) throws SQLException;

    /**
     * Met à jour les détails modifiables du signalement, sans modifier son
     * statut, son signalement original ni son mode de création anonyme.
     * Le mode anonyme est immuable via cette opération, car sa modification
     * doit aussi traiter l'empreinte code_suivi_hash par une opération dédiée.
     * Les transitions de statut sont réservées aux opérations métier dédiées
     * et doivent être historisées.
     */
    void updateDetails(Signalement signalement) throws SQLException;

    /**
     * Enregistre l'association à un signalement original et le statut DOUBLON.
     * Le Service doit valider la transition et insérer l'HistoriqueStatut
     * correspondant dans la même transaction JDBC.
     */
    void markAsDuplicate(long signalementId, long originalSignalementId) throws SQLException;
}
