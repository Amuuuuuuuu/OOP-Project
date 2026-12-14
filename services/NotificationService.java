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

/** Orchestration des notifications, préférences polymorphes et accès du destinataire connecté. */
public final class NotificationService {
    private final NotificationDAO notificationDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final ContexteAuthentification contexteAuthentification;

    public NotificationService(NotificationDAO notificationDAO, UtilisateurDAO utilisateurDAO,
                                ContexteAuthentification contexteAuthentification) {
        if (notificationDAO == null || utilisateurDAO == null || contexteAuthentification == null) {
            throw new IllegalArgumentException("DAO et contexte d'authentification obligatoires.");
        }
        this.notificationDAO = notificationDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.contexteAuthentification = contexteAuthentification;
    }

    /**
     * Opération système : recharge le véritable sous-type avant d'appliquer
     * les préférences de canal. Elle ne constitue pas une opération de lecture
     * exposée à l'utilisateur connecté.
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

    /** Consulte uniquement les notifications du compte associé à la session courante. */
    public List<Notification> consulterNotifications() throws SQLException {
        long destinataireId = utilisateurConnecte().getId();
        return hydraterDestinataires(
                notificationDAO.findByDestinataireId(destinataireId), destinataireId);
    }

    /** Consulte uniquement les notifications non lues du compte associé à la session courante. */
    public List<Notification> consulterNotificationsNonLues() throws SQLException {
        long destinataireId = utilisateurConnecte().getId();
        return hydraterDestinataires(
                notificationDAO.findUnreadByDestinataireId(destinataireId), destinataireId);
    }

    private Utilisateur utilisateurConnecte() {
        Optional<Utilisateur> session = contexteAuthentification.getUtilisateurConnecte();
        if (session == null) {
            throw new IllegalStateException("Le contexte d'authentification a retourné null.");
        }
        Utilisateur utilisateur = session.orElseThrow(
                () -> new SecurityException("Une session authentifiée est obligatoire."));
        if (!utilisateur.isActif() || utilisateur.getId() <= 0) {
            throw new SecurityException("Un utilisateur actif et persistant est obligatoire.");
        }
        return utilisateur;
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
