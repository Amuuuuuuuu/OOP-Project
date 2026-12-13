package dao.interfaces;

import model.enums.StatutEnvoi;
import model.notification.Notification;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistance des notifications et de leur état d'envoi/lecture.
 *
 * findPendingToSend() est une lecture et ne réserve pas les notifications.
 * Tant que le schéma ne possède pas d'état EN_COURS ou de mécanisme de bail,
 * le Service doit garantir un seul dispatcher actif (ou un verrou distribué)
 * pour éviter que plusieurs workers envoient la même notification.
 */
public interface NotificationDAO {

    Optional<Notification> findById(long notificationId) throws SQLException;

    List<Notification> findByDestinataireId(long utilisateurId) throws SQLException;

    List<Notification> findUnreadByDestinataireId(long utilisateurId) throws SQLException;

    /**
     * Retourne au maximum limit notifications EN_ATTENTE.
     * Cette méthode ne les marque pas comme réservées.
     */
    List<Notification> findPendingToSend(int limit) throws SQLException;

    long insert(Notification notification) throws SQLException;

    /** Enregistre le résultat de livraison et la date d'envoi correspondante. */
    void updateDeliveryStatus(
            long notificationId, StatutEnvoi statut, LocalDateTime dateEnvoi
    ) throws SQLException;

    /** Renseigne date_lecture; l'appel répété ne doit pas effacer cette date. */
    void markAsRead(long notificationId, LocalDateTime dateLecture) throws SQLException;
}
