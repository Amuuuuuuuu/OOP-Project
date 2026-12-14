package service;

import dao.jdbc.JdbcInterventionDAO;
import dao.jdbc.JdbcPieceJointeDAO;
import dao.jdbc.JdbcSignalementDAO;
import dao.jdbc.JdbcTransactionManager;
import dao.jdbc.SqlTransactionCompletionException;
import dao.interfaces.InterventionDAO;
import dao.interfaces.PieceJointeDAO;
import dao.interfaces.SignalementDAO;
import model.enums.CategoriePieceJointe;
import model.intervention.Intervention;
import model.signalement.PieceJointe;
import model.signalement.Signalement;
import model.utilisateur.Utilisateur;
import model.utilisateur.Administrateur;
import model.utilisateur.Citoyen;
import model.utilisateur.Agent;
import service.stockage.EntreeManifesteFichier;
import service.stockage.FichierEntrant;
import service.stockage.ManifesteFichier;
import service.stockage.StockagePrive;
import service.stockage.SurveillanceLeaseStockage;
import service.stockage.VerrouTentative;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Orchestre le stockage privé et la persistance des métadonnées des pièces jointes.
 *
 * Les fichiers sont préparés avant la transaction, promus pendant la transaction,
 * puis conservés uniquement si COMMIT réussit. En cas d'échec COMMIT, le manifeste
 * est marqué COMMIT_INCERTAIN avant la libération de la connexion.
 */
public final class PieceJointeService {
    private final JdbcTransactionManager transactionManager;
    private final StockagePrive stockage;
    private final ContexteAuthentification contexteAuthentification;

    public PieceJointeService(StockagePrive stockage,
                              ContexteAuthentification contexteAuthentification) {
        this(stockage, contexteAuthentification, new JdbcTransactionManager());
    }

    public PieceJointeService(StockagePrive stockage,
                              ContexteAuthentification contexteAuthentification,
                              JdbcTransactionManager transactionManager) {
        this.stockage = Objects.requireNonNull(stockage, "Le stockage privé est obligatoire.");
        this.contexteAuthentification = Objects.requireNonNull(
                contexteAuthentification, "Le contexte d'authentification est obligatoire.");
        this.transactionManager = Objects.requireNonNull(
                transactionManager, "Le gestionnaire de transactions est obligatoire.");
    }

    /**
     * Ajoute un fichier à un signalement existant.
     * APRES_INTERVENTION exige une intervention appartenant au signalement.
     * Les autres catégories interdisent toute intervention associée.
     */
    public long ajouter(long signalementId, Long interventionId,
                        CategoriePieceJointe categorie, String description,
                        FichierEntrant fichier) throws SQLException, IOException {
        if (signalementId <= 0) throw new IllegalArgumentException("Identifiant de signalement invalide.");
        Objects.requireNonNull(categorie, "La catégorie de pièce jointe est obligatoire.");
        Objects.requireNonNull(fichier, "Le fichier entrant est obligatoire.");
        String descriptionNormalisee = normaliserDescription(description);

        Utilisateur auteur = utilisateurConnecte();
        final FichierEntrant fichierValide = ValidateurFichierPieceJointe.valider(fichier);
        boolean apresIntervention = categorie == CategoriePieceJointe.APRES_INTERVENTION;
        if (apresIntervention != (interventionId != null)) {
            throw new IllegalArgumentException(
                    "APRES_INTERVENTION exige une intervention; les autres catégories l'interdisent.");
        }
        if (interventionId != null && interventionId <= 0) {
            throw new IllegalArgumentException("Identifiant d'intervention invalide.");
        }

        Signalement signalementPrealable = new JdbcSignalementDAO().findById(signalementId)
                .orElseThrow(() -> new IllegalArgumentException("Signalement introuvable."));
        Intervention interventionPrealable = null;
        if (interventionId != null) {
            interventionPrealable = new JdbcInterventionDAO().findById(interventionId)
                    .orElseThrow(() -> new IllegalArgumentException("Intervention introuvable."));
        }
        if (!AutorisationPieceJointe.peutAjouter(
                auteur, signalementPrealable, interventionPrealable, categorie)) {
            throw new SecurityException("Ajout de pièce jointe non autorisé pour ce dossier.");
        }

        UUID operationId = UUID.randomUUID();
        UUID tentativeId = UUID.randomUUID();
        AtomicBoolean commitIncertain = new AtomicBoolean(false);
        AtomicBoolean conserverTentative = new AtomicBoolean(false);
        AtomicBoolean rollbackConfirme = new AtomicBoolean(true);
        AtomicBoolean verrouMysqlDetenu = new AtomicBoolean(false);

        Optional<service.stockage.VerrouTentative> verrouOptionnel;
        try {
            verrouOptionnel = stockage.essayerVerrouillerTentative(tentativeId);
        } catch (IOException lockFailure) {
            try { fichierValide.contenu().close(); }
            catch (IOException closeFailure) { lockFailure.addSuppressed(closeFailure); }
            throw lockFailure;
        }
        if (verrouOptionnel.isEmpty()) {
            try { fichierValide.contenu().close(); }
            catch (IOException ignored) { }
            throw new IOException("Impossible de réserver la tentative de stockage.");
        }

        try (service.stockage.VerrouTentative verrouFichier = verrouOptionnel.get()) {
            ManifesteFichier manifeste;
            try {
                manifeste = stockage.preparer(
                        operationId, tentativeId, "utilisateur:" + auteur.getId(), List.of(fichierValide));
            } catch (IOException | RuntimeException preparationFailure) {
                // La préparation peut avoir persisté le manifeste avant une erreur de copie.
                try { fichierValide.contenu().close(); }
                catch (IOException closeFailure) { preparationFailure.addSuppressed(closeFailure); }
                try { stockage.abandonner(tentativeId); }
                catch (IOException cleanupFailure) { preparationFailure.addSuppressed(cleanupFailure); }
                throw preparationFailure;
            }

            SurveillanceLeaseStockage heartbeat =
                    SurveillanceLeaseStockage.demarrer(stockage, tentativeId, stockage.intervalleHeartbeat());
            try {
                long id;
                try {
                    id = transactionManager.executeInTransaction(connection -> {
                    boolean obtenu;
                    try {
                        obtenu = acquerirVerrouMysql(connection, tentativeId);
                    } catch (SQLException lockFailure) {
                        conserverTentative.set(true);
                        invaliderConnexion(connection, lockFailure);
                        throw lockFailure;
                    }
                    if (!obtenu) {
                        conserverTentative.set(true);
                        throw new SQLException("GET_LOCK indisponible ; tentative conservée pour réconciliation.");
                    }
                    verrouMysqlDetenu.set(true);

                    try {
                        heartbeat.verifierSante();
                        stockage.verifierLeaseEtVerrou(tentativeId);
                    } catch (IOException | RuntimeException leaseFailure) {
                        conserverTentative.set(true);
                        throw new SQLException("Lease ou verrou fichier perdu.", leaseFailure);
                    }

                    SignalementDAO signalementDAO = new JdbcSignalementDAO(connection);
                    InterventionDAO interventionDAO = new JdbcInterventionDAO(connection);
                    PieceJointeDAO pieceJointeDAO = new JdbcPieceJointeDAO(connection);

                    Signalement signalement = signalementDAO.findByIdForUpdate(signalementId)
                            .orElseThrow(() -> new SQLException("Signalement introuvable : " + signalementId));

                    Intervention intervention = null;
                    if (interventionId != null) {
                        intervention = interventionDAO.findByIdForUpdate(interventionId)
                                .orElseThrow(() -> new SQLException("Intervention introuvable : " + interventionId));
                        if (intervention.getAffectation() == null
                                || intervention.getAffectation().getSignalement() == null
                                || intervention.getAffectation().getSignalement().getId() != signalementId) {
                            throw new SecurityException(
                                    "L'intervention ne dépend pas du signalement indiqué.");
                        }
                    }

                    if (!AutorisationPieceJointe.peutAjouter(auteur, signalement, intervention, categorie)) {
                        throw new SecurityException("Ajout de pièce jointe non autorisé pour ce dossier.");
                    }

                    try {
                        heartbeat.verifierSante();
                        stockage.verifierLeaseEtVerrou(tentativeId);
                        stockage.promouvoir(tentativeId);
                    } catch (IOException | RuntimeException storageFailure) {
                        throw new SQLException("Impossible de promouvoir les fichiers privés.", storageFailure);
                    }

                    EntreeManifesteFichier entree = manifeste.fichiers().get(0);
                    PieceJointe piece = new PieceJointe();
                    piece.setSignalement(signalement);
                    piece.setIntervention(intervention);
                    piece.setAuteur(auteur);
                    piece.setNomFichier(fichierValide.nomOriginal());
                    piece.setCheminFichier(entree.cleFinale());
                    piece.setTypeFichier(fichierValide.type());
                    piece.setCategoriePieceJointe(categorie);
                    piece.setDescription(descriptionNormalisee);
                    piece.setDateAjout(LocalDateTime.now());
                    return pieceJointeDAO.insert(piece, tentativeId);
                }, (connection, commitFailure) -> {
                    commitIncertain.set(true);
                    heartbeat.close();
                    try {
                        stockage.marquerCommitIncertain(tentativeId);
                    } catch (IOException storageFailure) {
                        commitFailure.addSuppressed(storageFailure);
                    }
                }, (connection, commitConfirmed, rollbackWasConfirmed) -> {
                    rollbackConfirme.set(commitConfirmed || rollbackWasConfirmed);
                    heartbeat.close();
                    if (!commitConfirmed && !rollbackWasConfirmed) {
                        conserverTentative.set(true);
                        invaliderConnexion(connection, null);
                        verrouMysqlDetenu.set(false);
                        return;
                    }
                    if (verrouMysqlDetenu.getAndSet(false)
                            && !libererVerrouMysql(connection, tentativeId)) {
                        conserverTentative.set(true);
                        invaliderConnexion(connection, null);
                    }
                    });
                } catch (SqlTransactionCompletionException completionFailure) {
                    if (!completionFailure.isCommitConfirmed()) throw completionFailure;
                    // Le COMMIT est confirmé : conserver le résultat métier et ne jamais
                    // déclencher de nettoyage compensatoire sur un fichier référencé en base.
                    Object committedResult = completionFailure.getTransactionResult();
                    if (!(committedResult instanceof Long committedId)) throw completionFailure;
                    id = committedId;
                    commitIncertain.set(true);
                    conserverTentative.set(true);
                    heartbeat.close();
                }

                heartbeat.close();
                try {
                    stockage.finaliser(tentativeId);
                } catch (IOException finalisationFailure) {
                    commitIncertain.set(true);
                    try {
                        stockage.marquerCommitIncertain(tentativeId);
                        stockage.reconcilierCommitIncertain(tentativeId, true);
                    } catch (IOException reconciliationFailure) {
                        finalisationFailure.addSuppressed(reconciliationFailure);
                        throw finalisationFailure;
                    }
                }
                return id;
            } catch (SQLException | RuntimeException | IOException failure) {
                heartbeat.close();
                if (!commitIncertain.get() && !conserverTentative.get() && rollbackConfirme.get()) {
                    try {
                        stockage.abandonner(tentativeId);
                    } catch (IOException cleanupFailure) {
                        failure.addSuppressed(cleanupFailure);
                    }
                }
                throw failure;
            }
        }
    }

    /**
     * Consulte les métadonnées d'un signalement après contrôle de propriété
     * citoyen ou de responsabilité d'intervention pour un agent.
     */
    public List<PieceJointe> consulterParSignalement(long signalementId) throws SQLException {
        if (signalementId <= 0) throw new IllegalArgumentException("Identifiant de signalement invalide.");
        Utilisateur acteur = utilisateurConnecte();

        Signalement signalement = new JdbcSignalementDAO().findById(signalementId)
                .orElseThrow(() -> new IllegalArgumentException("Signalement introuvable."));
        List<Intervention> interventions = acteur instanceof Agent
                ? new JdbcInterventionDAO().findBySignalementId(signalementId)
                : List.of();

        if (!AutorisationPieceJointe.peutConsulterSignalement(acteur, signalement, interventions)) {
            throw new SecurityException("Accès aux pièces jointes de ce signalement non autorisé.");
        }
        return new JdbcPieceJointeDAO().findBySignalementId(signalementId);
    }

    /**
     * Consulte les métadonnées d'une intervention. Un agent doit en être
     * le responsable; un citoyen doit être lié au signalement parent.
     */
    public List<PieceJointe> consulterParIntervention(long interventionId) throws SQLException {
        if (interventionId <= 0) throw new IllegalArgumentException("Identifiant d'intervention invalide.");
        Utilisateur acteur = utilisateurConnecte();

        Intervention intervention = new JdbcInterventionDAO().findById(interventionId)
                .orElseThrow(() -> new IllegalArgumentException("Intervention introuvable."));
        if (intervention.getAffectation() == null
                || intervention.getAffectation().getSignalement() == null) {
            throw new SQLException("L'intervention ne possède pas de signalement parent hydraté.");
        }
        long signalementId = intervention.getAffectation().getSignalement().getId();
        Signalement signalement = new JdbcSignalementDAO().findById(signalementId)
                .orElseThrow(() -> new SQLException("Signalement parent introuvable."));

        if (!AutorisationPieceJointe.peutConsulterIntervention(acteur, signalement, intervention)) {
            throw new SecurityException("Accès aux pièces jointes de cette intervention non autorisé.");
        }
        return new JdbcPieceJointeDAO().findByInterventionId(interventionId);
    }

    /**
     * Télécharge une pièce jointe après vérification de l'accès au signalement
     * ou à l'intervention exacte à laquelle elle est rattachée.
     */
    public FichierTelecharge telecharger(long pieceJointeId) throws SQLException, IOException {
        if (pieceJointeId <= 0) {
            throw new IllegalArgumentException("Identifiant de pièce jointe invalide.");
        }
        Utilisateur acteur = utilisateurConnecte();
        PieceJointe piece = new JdbcPieceJointeDAO().findById(pieceJointeId)
                .orElseThrow(() -> new IllegalArgumentException("Pièce jointe introuvable."));
        if (piece.getSignalement() == null || piece.getSignalement().getId() <= 0) {
            throw new SQLException("La pièce jointe ne possède pas de signalement valide.");
        }
        Signalement signalement = new JdbcSignalementDAO().findById(piece.getSignalement().getId())
                .orElseThrow(() -> new SQLException("Signalement parent introuvable."));

        Intervention intervention = null;
        List<Intervention> interventionsDuSignalement = List.of();
        if (piece.getIntervention() != null) {
            intervention = new JdbcInterventionDAO().findById(piece.getIntervention().getId())
                    .orElseThrow(() -> new SQLException("Intervention liée introuvable."));
            if (intervention.getAffectation() == null
                    || intervention.getAffectation().getSignalement() == null
                    || intervention.getAffectation().getSignalement().getId() != signalement.getId()) {
                throw new SQLException("La pièce jointe référence une intervention d'un autre signalement.");
            }
        } else if (acteur instanceof Agent) {
            interventionsDuSignalement = new JdbcInterventionDAO()
                    .findBySignalementId(signalement.getId());
        }

        if (!AutorisationPieceJointe.peutTelecharger(
                acteur, signalement, intervention, interventionsDuSignalement)) {
            throw new SecurityException("Téléchargement de cette pièce jointe non autorisé.");
        }
        if (piece.getCheminFichier() == null || piece.getCheminFichier().isBlank()
                || piece.getNomFichier() == null || piece.getNomFichier().isBlank()
                || piece.getTypeFichier() == null) {
            throw new SQLException("Les métadonnées de la pièce jointe sont incomplètes.");
        }

        return new FichierTelecharge(
                piece.getNomFichier(), piece.getTypeFichier(),
                stockage.ouvrirFichierFinal(piece.getCheminFichier()));
    }

    /**
     * Met à jour la description uniquement. Le contenu binaire et sa clé restent immuables.
     */
    public void modifierDescription(long pieceJointeId, String description) throws SQLException {
        if (pieceJointeId <= 0) throw new IllegalArgumentException("Identifiant de pièce jointe invalide.");
        Utilisateur acteur = utilisateurConnecte();
        String valeur = normaliserDescription(description);
        if (valeur == null) throw new IllegalArgumentException("La description ne peut pas être vide.");
        // L'identité de l'auteur est vérifiée dans la même instruction SQL
        // que l'UPDATE afin d'éviter une fenêtre TOCTOU entre lecture et écriture.
        boolean updated = new JdbcPieceJointeDAO().updateDescriptionIfAuthor(
                pieceJointeId, acteur.getId(), valeur);
        if (!updated) {
            // Même réponse si la pièce n'existe pas ou appartient à un autre utilisateur.
            throw new SecurityException(
                    "Pièce jointe introuvable ou modification non autorisée.");
        }
    }

    /**
     * Supprime les métadonnées dans une transaction, puis le fichier privé après COMMIT.
     * Si COMMIT échoue ou reste incertain, le fichier physique est conservé.
     */
    public boolean supprimer(long pieceJointeId) throws SQLException, IOException {
        if (pieceJointeId <= 0) throw new IllegalArgumentException("Identifiant de pièce jointe invalide.");
        Utilisateur acteur = utilisateurConnecte();
        Optional<String> chemin = transactionManager.executeInTransaction(connection -> {
            PieceJointeDAO dao = new JdbcPieceJointeDAO(connection);
            PieceJointe piece = dao.findById(pieceJointeId)
                    .orElseThrow(() -> new IllegalArgumentException("Pièce jointe introuvable."));
            verifierAuteur(piece, acteur);
            return dao.deleteAndGetStoragePath(pieceJointeId);
        });
        if (chemin.isEmpty()) return false;
        // Ne jamais supprimer un binaire encore référencé par une autre ligne.
        List<String> referencesRestantes = new JdbcPieceJointeDAO()
                .findStoragePathsReferencedOutsideSignalement(null, List.of(chemin.get()));
        if (referencesRestantes.isEmpty()) {
            stockage.supprimerFichierFinal(chemin.get());
        }
        return true;
    }

    private static boolean acquerirVerrouMysql(Connection connection, UUID tentativeId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
            statement.setString(1, "civitrack:tent:" + tentativeId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1 && !rs.wasNull();
            }
        } catch (SQLException e) {
            try { connection.abort(Runnable::run); }
            catch (SQLException abortFailure) { e.addSuppressed(abortFailure); }
            throw e;
        }
    }

    private static boolean libererVerrouMysql(Connection connection, UUID tentativeId) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, "civitrack:tent:" + tentativeId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1 && !rs.wasNull();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private static void invaliderConnexion(Connection connection, Throwable cause) {
        try {
            connection.abort(Runnable::run);
        } catch (SQLException abortFailure) {
            if (cause != null) cause.addSuppressed(abortFailure);
        }
    }

    private static void verifierAuteur(PieceJointe piece, Utilisateur acteur) {
        if (piece.getAuteur() == null || piece.getAuteur().getId() != acteur.getId()) {
            throw new SecurityException(
                    "Seul l'auteur d'une pièce jointe peut modifier sa description ou la supprimer.");
        }
    }

    private Utilisateur utilisateurConnecte() {
        Optional<Utilisateur> session = contexteAuthentification.getUtilisateurConnecte();
        if (session == null) throw new IllegalStateException("Contexte d'authentification invalide.");
        Utilisateur utilisateur = session.orElseThrow(
                () -> new SecurityException("Une session authentifiée est obligatoire."));
        if (!utilisateur.isActif() || utilisateur.getId() <= 0) {
            throw new SecurityException("Un utilisateur actif et persistant est obligatoire.");
        }
        return utilisateur;
    }

    private static String normaliserDescription(String description) {
        if (description == null) return null;
        String valeur = description.trim();
        return valeur.isEmpty() ? null : valeur;
    }
}
