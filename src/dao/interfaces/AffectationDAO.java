package dao.interfaces;

import model.intervention.Affectation;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Persistance des affectations d'un signalement à un service.
 * Les changements d'affectation et le statut/historique du signalement
 * doivent être coordonnés dans une transaction par le Service.
 */
public interface AffectationDAO {

    Optional<Affectation> findById(long affectationId) throws SQLException;

    Optional<Affectation> findActiveBySignalementId(long signalementId) throws SQLException;

    List<Affectation> findBySignalementId(long signalementId) throws SQLException;

    List<Affectation> findByServiceId(long serviceId) throws SQLException;

    /**
     * Crée une affectation. Le signalement, le service et l'administrateur
     * doivent exister. La contrainte SQL interdit deux affectations actives
     * pour un même signalement.
     */
    long insert(Affectation affectation) throws SQLException;

    /** Modifie uniquement le commentaire, sans changer les relations. */
    void updateComment(long affectationId, String commentaire) throws SQLException;

    /**
     * Clôture une affectation active. La date doit être >= date_affectation.
     * Une affectation clôturée ne peut pas être réactivée par cette méthode.
     */
    void close(long affectationId, java.time.LocalDateTime dateFin) throws SQLException;
}
