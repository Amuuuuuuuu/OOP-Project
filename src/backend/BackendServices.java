package backend;

import dao.jdbc.JdbcNotificationDAO;
import dao.jdbc.JdbcUtilisateurDAO;
import service.NotificationService;
import service.SignalementService;
import service.authentification.BackendAuthentification;

import java.util.Objects;

/** Composition des Services métier exposés par les routes HTTP. */
public final class BackendServices {
    private final SignalementService signalements;
    private final NotificationService notifications;

    public BackendServices(BackendAuthentification authentification) {
        Objects.requireNonNull(authentification, "BackendAuthentification obligatoire.");
        var contexte = authentification.contexteAuthentification();
        this.signalements = new SignalementService(contexte);
        this.notifications = new NotificationService(
                new JdbcNotificationDAO(), new JdbcUtilisateurDAO(), contexte);
    }

    public SignalementService signalements() {
        return signalements;
    }

    public NotificationService notifications() {
        return notifications;
    }
}
