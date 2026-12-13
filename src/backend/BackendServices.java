package backend;

import config.DatabaseConnection;
import dao.jdbc.JdbcNotificationDAO;
import dao.jdbc.JdbcUtilisateurDAO;
import dao.jdbc.JdbcZoneGeographiqueDAO;
import service.CreationSignalementService;
import service.NotificationService;
import service.PieceJointeService;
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
    private final PieceJointeService piecesJointes;
    private final CreationSignalementService creationSignalement;
    private final QuestionnaireService questionnaire;

    public BackendServices(BackendAuthentification authentification) throws IOException {
        Objects.requireNonNull(authentification, "BackendAuthentification obligatoire.");
        var contexte = authentification.contexteAuthentification();
        var stockage = ConfigurationStockagePrive.creerDepuisEnvironnement();
        this.questionnaire = new QuestionnaireService();
        this.signalements = new SignalementService(contexte);
        this.notifications = new NotificationService(
                new JdbcNotificationDAO(), new JdbcUtilisateurDAO(), contexte);
        this.piecesJointes = new PieceJointeService(stockage, contexte);
        this.creationSignalement = new CreationSignalementService(
                DatabaseConnection::getConnection,
                stockage,
                contexte,
                new ZoneGeographiqueService(new JdbcZoneGeographiqueDAO()),
                questionnaire,
                System.err::println);
    }

    public SignalementService signalements() { return signalements; }
    public NotificationService notifications() { return notifications; }
    public PieceJointeService piecesJointes() { return piecesJointes; }
    public CreationSignalementService creationSignalement() { return creationSignalement; }
    public QuestionnaireService questionnaire() { return questionnaire; }
}
