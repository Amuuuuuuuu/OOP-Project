package backend;

import config.DatabaseConnection;
import dao.jdbc.JdbcNotificationDAO;
import dao.jdbc.JdbcUtilisateurDAO;
import dao.jdbc.JdbcZoneGeographiqueDAO;
import service.CreationSignalementService;
import service.NotificationService;
import service.QuestionnaireService;
import service.SignalementService;
import service.ZoneGeographiqueService;
import service.authentification.BackendAuthentification;
import service.stockage.ConfigurationStockagePrive;

import java.io.IOException;
import java.util.Objects;

/** Composition des Services métier exposés par les routes HTTP. */
public final class BackendServices {
    private final SignalementService signalements;
    private final NotificationService notifications;
    private final CreationSignalementService creationSignalements;
    private final QuestionnaireService questionnaire;

    public BackendServices(BackendAuthentification authentification) throws IOException {
        Objects.requireNonNull(authentification, "BackendAuthentification obligatoire.");
        var contexte = authentification.contexteAuthentification();
        this.signalements = new SignalementService(contexte);
        this.notifications = new NotificationService(
                new JdbcNotificationDAO(), new JdbcUtilisateurDAO(), contexte);
        this.questionnaire = new QuestionnaireService();
        this.creationSignalements = new CreationSignalementService(
                DatabaseConnection::getConnection,
                ConfigurationStockagePrive.creerDepuisEnvironnement(),
                contexte,
                new ZoneGeographiqueService(new JdbcZoneGeographiqueDAO()),
                questionnaire,
                message -> System.err.println("[CiviTrack storage] " + message));
    }

    public SignalementService signalements() {
        return signalements;
    }

    public NotificationService notifications() {
        return notifications;
    }

    public CreationSignalementService creationSignalements() {
        return creationSignalements;
    }

    public QuestionnaireService questionnaire() {
        return questionnaire;
    }
}
