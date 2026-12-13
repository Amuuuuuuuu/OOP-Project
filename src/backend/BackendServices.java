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
import java.time.Duration;
import java.util.Objects;

/** Composition des Services métier exposés par les routes HTTP. */
public final class BackendServices implements AutoCloseable {
    private final SignalementService signalements;
    private final NotificationService notifications;
    private final PieceJointeService piecesJointes;
    private final CreationSignalementService creationSignalement;
    private final QuestionnaireService questionnaire;
    private final service.ReconciliationService reconciliation;

    public BackendServices(BackendAuthentification authentification) throws IOException {
        Objects.requireNonNull(authentification, "BackendAuthentification obligatoire.");
        var contexte = authentification.contexteAuthentification();
        var stockage = ConfigurationStockagePrive.creerDepuisEnvironnement();
        this.reconciliation = new service.ReconciliationService(stockage, System.err::println);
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

    /**
     * Exécute un passage initial avant l'ouverture du Backend HTTP, puis
     * programme les passages périodiques. Une indisponibilité temporaire de
     * la base ou du stockage est journalisée ; le planificateur réessaiera.
     */
    public void demarrerReconciliation(Duration periode) {
        Objects.requireNonNull(periode, "La période de réconciliation est obligatoire.");
        try {
            var rapport = reconciliation.reconcilier();
            System.err.println("CiviTrack reconciliation initiale : manifestes="
                    + rapport.manifestesExamines() + ", traitees=" + rapport.tentativesTraitees()
                    + ", ignorees=" + rapport.tentativesIgnorees() + ", erreurs=" + rapport.erreurs());
        } catch (IOException | RuntimeException e) {
            System.err.println("AVERTISSEMENT reconciliation initiale : "
                    + e.getClass().getSimpleName() + " ; nouvel essai périodique prévu");
        }
        reconciliation.demarrerPeriodiquement(periode);
    }

    @Override
    public void close() {
        reconciliation.close();
    }
}
