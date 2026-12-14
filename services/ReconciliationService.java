package service;

import dao.jdbc.JdbcPieceJointeDAO;
import dao.jdbc.JdbcSignalementDAO;
import dao.jdbc.SqlConnectionProvider;
import model.signalement.Signalement;
import service.stockage.EtatManifesteFichier;
import service.stockage.ManifesteFichier;
import service.stockage.StockagePrive;
import service.stockage.VerrouTentative;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Réconcilie les manifestes de stockage abandonnés après un arrêt brutal.
 *
 * La lease sert uniquement à détecter les tentatives candidates. Toute décision
 * de nettoyage exige ensuite le verrou fichier, puis GET_LOCK sur une connexion
 * JDBC dédiée et des lectures effectuées sur la base primaire.
 */
public final class ReconciliationService implements AutoCloseable {
    private final StockagePrive stockage;
    private final SqlConnectionProvider connectionProvider;
    private final Consumer<String> journal;
    private final AtomicBoolean executionEnCours = new AtomicBoolean();
    private ScheduledExecutorService planificateur;
    private boolean ferme;

    public ReconciliationService(StockagePrive stockage, Consumer<String> journal) {
        this(stockage, config.DatabaseConnection::getConnection, journal);
    }

    public ReconciliationService(
            StockagePrive stockage,
            SqlConnectionProvider connectionProvider,
            Consumer<String> journal) {
        this.stockage = Objects.requireNonNull(stockage, "Le stockage est obligatoire.");
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider, "Le fournisseur JDBC est obligatoire.");
        this.journal = Objects.requireNonNull(journal, "Le journal est obligatoire.");
    }

    /** À appeler au démarrage du Backend, puis à intervalles réguliers. */
    public RapportReconciliation reconcilier() throws IOException {
        if (!executionEnCours.compareAndSet(false, true)) {
            return new RapportReconciliation(0, 0, 0, 1);
        }
        int examines = 0;
        int traites = 0;
        int ignores = 0;
        int erreurs = 0;
        try {
            List<UUID> tentatives = stockage.listerTentatives();
            for (UUID idTentative : tentatives) {
                examines++;
                try {
                    ResultatTentative resultat = reconcilierUne(idTentative);
                    switch (resultat) {
                        case TRAITEE -> traites++;
                        case IGNOREE -> ignores++;
                    }
                } catch (SQLException | IOException | RuntimeException e) {
                    erreurs++;
                    journal.accept("AVERTISSEMENT reconciliation idTentative="
                            + idTentative + " ; conservation des fichiers ; " + e.getClass().getSimpleName());
                }
            }
        } finally {
            executionEnCours.set(false);
        }
        return new RapportReconciliation(examines, traites, ignores, erreurs);
    }

    /**
     * Programme les passages périodiques. Le premier passage au démarrage doit
     * être déclenché explicitement par reconcilier().
     */
    public synchronized void demarrerPeriodiquement(Duration periode) {
        Objects.requireNonNull(periode, "La période est obligatoire.");
        if (periode.isZero() || periode.isNegative() || periode.toMillis() <= 0) {
            throw new IllegalArgumentException("La période de réconciliation doit être positive.");
        }
        if (ferme) {
            throw new IllegalStateException("Le service de réconciliation est fermé.");
        }
        if (planificateur != null) {
            throw new IllegalStateException("Le planificateur de réconciliation est déjà démarré.");
        }
        planificateur = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "civitrack-reconciliation");
            thread.setDaemon(true);
            return thread;
        });
        planificateur.scheduleWithFixedDelay(() -> {
            try {
                reconcilier();
            } catch (IOException | RuntimeException e) {
                journal.accept("AVERTISSEMENT reconciliation ; passage périodique interrompu ; "
                        + e.getClass().getSimpleName());
            }
        }, periode.toMillis(), periode.toMillis(), TimeUnit.MILLISECONDS);
    }

    private ResultatTentative reconcilierUne(UUID idTentative) throws IOException, SQLException {
        ManifesteFichier premier = stockage.lireManifeste(idTentative);
        if (premier.leaseActive(java.time.Instant.now())) return ResultatTentative.IGNOREE;

        Optional<VerrouTentative> verrouOptionnel = stockage.essayerVerrouillerTentative(idTentative);
        if (verrouOptionnel.isEmpty()) return ResultatTentative.IGNOREE;

        try (VerrouTentative verrou = verrouOptionnel.get()) {
            ManifesteFichier stable = stockage.lireManifeste(idTentative);
            if (stable.leaseActive(java.time.Instant.now())) return ResultatTentative.IGNOREE;
            traiterSousVerrous(stable);
            return ResultatTentative.TRAITEE;
        }
    }

    private void traiterSousVerrous(ManifesteFichier manifeste) throws SQLException, IOException {
        String nomVerrou = "civitrack:tent:" + manifeste.idTentative();
        try (Connection connection = connectionProvider.getConnection()) {
            // Connexion dédiée, sans snapshot transactionnel persistant, vers la primaire.
            connection.setAutoCommit(true);
            if (!acquerirVerrouMysql(connection, nomVerrou)) {
                journal.accept("INFO reconciliation idTentative=" + manifeste.idTentative()
                        + " ; GET_LOCK indisponible ; nouvel essai ultérieur");
                return;
            }

            boolean verrouMysqlDetenu = true;
            try {
                JdbcPieceJointeDAO pieceJointeDAO = new JdbcPieceJointeDAO(connection);
                List<String> cheminsManifeste = manifeste.fichiers().stream()
                        .map(service.stockage.EntreeManifesteFichier::cleFinale).toList();

                // Le lien exact par tentative couvre aussi les uploads autonomes,
                // qui ne partagent pas nécessairement l'idOperation du Signalement.
                List<String> cheminsEnBase =
                        pieceJointeDAO.findStoragePathsByTentativeId(manifeste.idTentative()).stream()
                                .filter(cheminsManifeste::contains).toList();

                Long signalementLegacyId = null;
                if (cheminsEnBase.isEmpty()) {
                    // Compatibilité avec les manifestes créés avant la migration,
                    // lorsque les anciennes lignes n'avaient pas de tentative liée.
                    JdbcSignalementDAO signalementDAO = new JdbcSignalementDAO(connection);
                    Optional<Signalement> signalement =
                            signalementDAO.findByOperationId(manifeste.idOperation());
                    if (signalement.isPresent()) {
                        signalementLegacyId = signalement.get().getId();
                        cheminsEnBase = pieceJointeDAO.findStoragePathsBySignalementId(signalementLegacyId).stream()
                                .filter(cheminsManifeste::contains).toList();
                    }
                }

                // Pour une ancienne ligne NULL, l'exclusion par tentative ne peut pas
                // identifier sa propre ligne. Utiliser l'exclusion historique par Signalement.
                List<String> referencesExternes = signalementLegacyId == null
                        ? pieceJointeDAO.findStoragePathsReferencedOutsideTentative(
                                manifeste.idTentative(), cheminsManifeste)
                        : pieceJointeDAO.findStoragePathsReferencedOutsideSignalement(
                                signalementLegacyId, cheminsManifeste);
                stockage.reconcilierApresLecturePrimaire(
                        manifeste.idTentative(), cheminsEnBase, referencesExternes);
            } finally {
                if (verrouMysqlDetenu) libererVerrouMysql(connection, nomVerrou, manifeste.idTentative());
            }
        }
    }

    private boolean acquerirVerrouMysql(Connection connection, String nomVerrou) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
            statement.setString(1, nomVerrou);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1 && !rs.wasNull();
            }
        } catch (SQLException e) {
            // Résultat d'acquisition potentiellement inconnu : ne jamais rendre
            // cette session à un pool avec un verrou consultatif possiblement détenu.
            try { connection.abort(Runnable::run); }
            catch (SQLException abortException) { e.addSuppressed(abortException); }
            throw e;
        }
    }

    private void libererVerrouMysql(Connection connection, String nomVerrou, UUID idTentative) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, nomVerrou);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 1 && !rs.wasNull()) return;
            }
            throw new SQLException("RELEASE_LOCK n'a pas confirmé la libération.");
        } catch (SQLException e) {
            journal.accept("ERREUR reconciliation idTentative=" + idTentative
                    + " ; RELEASE_LOCK incertain ; connexion invalidée");
            try {
                connection.abort(Runnable::run);
            } catch (SQLException abortException) {
                e.addSuppressed(abortException);
            }
        }
    }

    @Override
    public synchronized void close() {
        ferme = true;
        if (planificateur == null) return;

        planificateur.shutdown();
        try {
            if (!planificateur.awaitTermination(5, TimeUnit.SECONDS)) {
                planificateur.shutdownNow();
                if (!planificateur.awaitTermination(5, TimeUnit.SECONDS)) {
                    journal.accept("ERREUR reconciliation ; arrêt du passage en cours non confirmé");
                }
            }
        } catch (InterruptedException e) {
            planificateur.shutdownNow();
            Thread.currentThread().interrupt();
            journal.accept("ERREUR reconciliation ; arrêt interrompu");
        }
    }

    private enum ResultatTentative { TRAITEE, IGNOREE }

    public record RapportReconciliation(int manifestesExamines, int tentativesTraitees,
                                         int tentativesIgnorees, int erreurs) { }
}
