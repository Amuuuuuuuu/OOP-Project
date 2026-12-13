package service;

import dao.interfaces.NotificationDAO;
import dao.interfaces.UtilisateurDAO;
import model.notification.Notification;
import model.interfaces.Notifiable;
import model.utilisateur.Utilisateur;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Orchestration des notifications et vérification polymorphe des préférences. */
public final class NotificationService {
    private final NotificationDAO notificationDAO;
    private final UtilisateurDAO utilisateurDAO;

    public NotificationService(NotificationDAO notificationDAO, UtilisateurDAO utilisateurDAO) {
        if (notificationDAO == null || utilisateurDAO == null) {
            throw new IllegalArgumentException("Les DAO sont obligatoires.");
        }
        this.notificationDAO = notificationDAO;
        this.utilisateurDAO = utilisateurDAO;
    }

    /**
     * Recharge le véritable sous-type avant d'appliquer les préférences.
     * L'appel accepteCanal est polymorphe : Citoyen redéfinit le comportement
     * hérité par rapport aux autres sous-types d'Utilisateur.
     */
    public long creerNotification(Notification notification) throws SQLException {
        if (notification == null || notification.getDestinataire() == null
                || notification.getCanal() == null) {
            throw new IllegalArgumentException("Notification, destinataire et canal sont obligatoires.");
        }
        long id = notification.getDestinataire().getId();
        verifierIdentifiant(id);
        Utilisateur destinataire = chargerUtilisateur(id);
        if (!destinataire.isActif()) {
            throw new IllegalStateException("Impossible de notifier un compte désactivé.");
        }
        Notifiable preferenceCanal = destinataire;
        if (!preferenceCanal.accepteCanal(notification.getCanal())) {
            throw new IllegalStateException("Le destinataire n'accepte pas ce canal de notification.");
        }
        notification.setDestinataire(destinataire);
        return notificationDAO.insert(notification);
    }

    public List<Notification> consulterNotifications(long destinataireId) throws SQLException {
        verifierIdentifiant(destinataireId);
        return hydraterDestinataires(
                notificationDAO.findByDestinataireId(destinataireId), destinataireId);
    }

    public List<Notification> consulterNotificationsNonLues(long destinataireId) throws SQLException {
        verifierIdentifiant(destinataireId);
        return hydraterDestinataires(
                notificationDAO.findUnreadByDestinataireId(destinataireId), destinataireId);
    }

    private Utilisateur chargerUtilisateur(long id) throws SQLException {
        Optional<Utilisateur> resultat = utilisateurDAO.findById(id);
        return resultat.orElseThrow(() -> new SQLException("Destinataire introuvable : " + id));
    }

    private List<Notification> hydraterDestinataires(
            List<Notification> notifications, long destinataireAttendu) throws SQLException {
        if (notifications == null) {
            throw new SQLException("Le DAO a retourné une liste nulle.");
        }
        List<Notification> resultat = new ArrayList<>(notifications.size());
        for (Notification notification : notifications) {
            if (notification == null || notification.getDestinataire() == null) {
                throw new SQLException("Notification sans destinataire valide.");
            }
            long id = notification.getDestinataire().getId();
            if (id != destinataireAttendu) {
                throw new SQLException("Notification retournée pour un autre destinataire.");
            }
            notification.setDestinataire(chargerUtilisateur(id));
            resultat.add(notification);
        }
        return resultat;
    }

    private static void verifierIdentifiant(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant doit être positif.");
        }
    }
}
