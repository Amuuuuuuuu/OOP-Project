package service;

import dao.jdbc.JdbcHistoriqueStatutDAO;
import dao.jdbc.JdbcPieceJointeDAO;
import dao.jdbc.JdbcReponseQuestionnaireDAO;
import dao.jdbc.JdbcSignalementDAO;
import dao.jdbc.SqlConnectionProvider;
import model.enums.CategoriePieceJointe;
import model.enums.Priorite;
import model.enums.StatutSignalement;
import model.signalement.HistoriqueStatut;
import model.signalement.PieceJointe;
import model.signalement.ReponseQuestionnaire;
import model.signalement.Signalement;
import model.utilisateur.Citoyen;
import model.utilisateur.Utilisateur;
import service.stockage.EntreeManifesteFichier;
import service.stockage.FichierEntrant;
import service.stockage.ManifesteFichier;
import service.stockage.StockagePrive;
import service.stockage.SurveillanceLeaseStockage;
import service.stockage.VerrouTentative;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Orchestre la création idempotente d'un signalement et de ses données associées.
 * Le citoyen est toujours obtenu depuis le contexte d'authentification Backend.
 */
public final class CreationSignalementService {
    private static final String PREFIXE_VERROU = "civitrack:tent:";
    private static final String REGEX_CODE_SUIVI = "[A-Z2-7]{20}";

    private final SqlConnectionProvider connectionProvider;
    private final StockagePrive stockage;
    private final ContexteAuthentification contexteAuthentification;
    private final ZoneGeographiqueService zoneService;
    private final QuestionnaireService questionnaireService;
    private final Consumer<String> journal;

    public CreationSignalementService(
            SqlConnectionProvider connectionProvider,
            StockagePrive stockage,
            ContexteAuthentification contexteAuthentification,
            ZoneGeographiqueService zoneService,
            QuestionnaireService questionnaireService,
            Consumer<String> journal) {
        this.connectionProvider = Objects.requireNonNull(connectionProvider);
        this.stockage = Objects.requireNonNull(stockage);
        this.contexteAuthentification = Objects.requireNonNull(contexteAuthentification);
        this.zoneService = Objects.requireNonNull(zoneService);
        this.questionnaireService = Objects.requireNonNull(questionnaireService);
        this.journal = Objects.requireNonNull(journal);
    }

    /**
     * L'idempotence est vérifiée avant les validations dépendantes du payload.
     * Le client doit réutiliser le même idOperation et le même code anonyme
     * jusqu'à réception d'un résultat confirmé.
     */
    public ResultatCreationSignalement creer(DemandeCreationSignalement demande)
            throws SQLException, IOException {
        Objects.requireNonNull(demande, "La demande est obligatoire.");
        if (demande.idOperation().version() != 4) {
            fermerFlux(demande.fichiers(), null);
            throw new IllegalArgumentException("idOperation doit être un UUID version 4.");
        }

        Optional<Utilisateur> session;
        Optional<Signalement> existant;
        try {
            session = Objects.requireNonNull(
                    contexteAuthentification.getUtilisateurConnecte(),
                    "Le contexte d'authentification a retourné null.");
            existant = lireParOperation(demande.idOperation());
        } catch (SQLException | RuntimeException e) {
            fermerFlux(demande.fichiers(), e);
            throw e;
        }
        Utilisateur acteur = session.orElse(null);

        if (existant.isPresent()) {
            try {
                verifierProprietaireRejeu(existant.get(), acteur, demande.codeSuivi());
                completerPromotionRejeu(existant.get());
                return resultat(existant.get(), true);
            } finally {
                fermerFlux(demande.fichiers(), null);
            }
        }

        try {
            validerDonnees(demande, acteur);
            var definition = questionnaireService.chargerDefinitionActive();
            List<String> erreursQuestionnaire =
                    questionnaireService.validerReponses(demande.reponsesQuestionnaire(), definition);
            if (!erreursQuestionnaire.isEmpty()) {
                throw new IllegalArgumentException(
                        "Questionnaire invalide : " + String.join(" ", erreursQuestionnaire));
            }
            Priorite prioriteSuggeree = questionnaireService.calculerPrioriteSuggeree(
                    demande.reponsesQuestionnaire(), definition);

            return creerNouvelle(demande, acteur, definition.version(), prioriteSuggeree);
        } catch (SQLException | IOException | RuntimeException e) {
            fermerFlux(demande.fichiers(), e);
            throw e;
        }
    }

    private ResultatCreationSignalement creerNouvelle(
            DemandeCreationSignalement demande,
            Utilisateur acteur,
            String versionQuestionnaire,
            Priorite prioriteSuggeree) throws SQLException, IOException {
        List<FichierEntrant> fichiersValides = validerFichiers(demande.fichiers());
        UUID idTentative = fichiersValides.isEmpty() ? null : UUID.randomUUID();
        VerrouTentative verrouFichier = null;
        SurveillanceLeaseStockage heartbeat = null;
        boolean manifestePrepare = false;

        try {
            if (idTentative != null) {
                Optional<VerrouTentative> verrou = stockage.essayerVerrouillerTentative(idTentative);
                if (verrou.isEmpty()) throw new IOException("Impossible de réserver la tentative de stockage.");
                verrouFichier = verrou.get();

                // preparer() persiste le manifeste avant la copie : une exception
                // peut donc laisser une tentative partielle à nettoyer.
                manifestePrepare = true;
                try {
                    stockage.preparer(demande.idOperation(),
                            idTentative, demande.creeAnonymement() ? "anonymous" : "citoyen:" + acteur.getId(),
                            fichiersValides);
                } catch (IOException | RuntimeException preparationFailure) {
                    try {
                        stockage.abandonner(idTentative);
                    } catch (IOException | RuntimeException cleanupFailure) {
                        preparationFailure.addSuppressed(cleanupFailure);
                        journal.accept("AVERTISSEMENT nettoyage après préparation partielle impossible ; idTentative="
                                + idTentative);
                    }
                    manifestePrepare = false;
                    throw preparationFailure;
                }
                heartbeat = SurveillanceLeaseStockage.demarrer(
                        stockage, idTentative, stockage.intervalleHeartbeat());
            }

            var zone = zoneService.determinerZone(
                    demande.latitude(), demande.longitude(), demande.idZoneManuelle());
            Signalement signalement = construireSignalement(
                    demande, acteur, zone, prioriteSuggeree);

            try {
                return persisterNouvelle(
                        demande, acteur, signalement, versionQuestionnaire,
                        fichiersValides, idTentative, heartbeat);
            } catch (SQLException e) {
                if (estViolationUnique(e)) {
                    Optional<Signalement> concurrent = lireParOperation(demande.idOperation());
                    if (concurrent.isPresent()) {
                        verifierProprietaireRejeu(concurrent.get(), acteur, demande.codeSuivi());
                        completerPromotionRejeu(concurrent.get());
                        return resultat(concurrent.get(), true);
                    }
                }
                throw e;
            }
        } catch (SQLException | IOException | RuntimeException e) {
            if (heartbeat != null) {
                heartbeat.close();
                heartbeat = null;
            }
            if (manifestePrepare && !(e instanceof TentativeAConserverException)
                    && !estEtatCommitIncertain(idTentative)) {
                nettoyerTentative(idTentative, e);
            }
            throw e;
        } finally {
            if (heartbeat != null) heartbeat.close();
            if (verrouFichier != null) verrouFichier.close();
            fermerFlux(fichiersValides, null);
            fermerFlux(demande.fichiers(), null);
        }
    }

    private ResultatCreationSignalement persisterNouvelle(
            DemandeCreationSignalement demande,
            Utilisateur acteur,
            Signalement signalement,
            String versionQuestionnaire,
            List<FichierEntrant> fichiers,
            UUID idTentative,
            SurveillanceLeaseStockage heartbeat) throws SQLException, IOException {
        Connection connection;
        try {
            connection = connectionProvider.getConnection();
        } catch (SQLException e) {
            throw e;
        }

        boolean transactionDemarree = false;
        boolean verrouMysqlDetenu = false;
        boolean commitEmis = false;
        boolean conserverTentative = false;
        try {
            try {
                connection.setAutoCommit(false);
                transactionDemarree = true;
            } catch (SQLException e) {
                fermerConnexion(connection, e);
                throw e;
            }

            if (idTentative != null) {
                boolean obtenu;
                try {
                    obtenu = acquerirVerrouMysql(connection, idTentative);
                } catch (SQLException e) {
                    conserverTentative = true;
                    invaliderConnexion(connection, e);
                    transactionDemarree = false;
                    throw new TentativeAConserverException("Résultat GET_LOCK incertain ; tentative conservée.", e);
                }
                if (!obtenu) {
                    conserverTentative = true;
                    boolean rollbackConfirme = rollback(connection, null);
                    if (!rollbackConfirme) invaliderConnexion(connection, null);
                    transactionDemarree = false;
                    fermerConnexion(connection, null);
                    throw new TentativeAConserverException("Verrou MySQL indisponible ; tentative conservée pour réconciliation.");
                }
                verrouMysqlDetenu = true;
                try {
                    heartbeat.verifierSante();
                    stockage.verifierLeaseEtVerrou(idTentative);
                } catch (IOException | RuntimeException leaseFailure) {
                    conserverTentative = true;
                    throw new TentativeAConserverException(
                            "Lease ou verrou fichier perdu ; tentative conservée.", leaseFailure);
                }
            }

            JdbcSignalementDAO signalementDAO = new JdbcSignalementDAO(connection);
            JdbcReponseQuestionnaireDAO reponseDAO = new JdbcReponseQuestionnaireDAO(connection);
            JdbcHistoriqueStatutDAO historiqueDAO = new JdbcHistoriqueStatutDAO(connection);
            JdbcPieceJointeDAO pieceJointeDAO = new JdbcPieceJointeDAO(connection);

            signalementDAO.insert(signalement, demande.creeAnonymement()
                    ? HexFormat.of().formatHex(empreinteCodeSuivi(demande.codeSuivi())) : null);

            for (ReponseQuestionnaire reponse : copierReponses(
                    demande.reponsesQuestionnaire(), versionQuestionnaire, signalement)) {
                reponseDAO.insert(reponse);
            }

            HistoriqueStatut historiqueInitial = new HistoriqueStatut();
            historiqueInitial.setSignalement(signalement);
            historiqueInitial.setAncienStatut(null);
            historiqueInitial.setNouveauStatut(StatutSignalement.EN_ATTENTE_VALIDATION);
            historiqueInitial.setDateModification(signalement.getDateCreation());
            historiqueInitial.setActeur(demande.creeAnonymement() ? null : acteur);
            historiqueInitial.setCommentaire("Création du signalement");
            historiqueDAO.insert(historiqueInitial);

            if (idTentative != null) {
                try {
                    heartbeat.verifierSante();
                    stockage.verifierLeaseEtVerrou(idTentative);
                } catch (IOException | RuntimeException leaseFailure) {
                    conserverTentative = true;
                    throw new TentativeAConserverException(
                            "Lease perdue avant promotion ; tentative conservée.", leaseFailure);
                }
                ManifesteFichier manifeste = stockage.lireManifeste(idTentative);
                for (EntreeManifesteFichier entree : manifeste.fichiers()) {
                    PieceJointe piece = new PieceJointe();
                    piece.setSignalement(signalement);
                    piece.setAuteur(demande.creeAnonymement() ? null : acteur);
                    piece.setNomFichier(entree.nomOriginal());
                    piece.setCheminFichier(entree.cleFinale());
                    piece.setTypeFichier(entree.type());
                    piece.setCategoriePieceJointe(CategoriePieceJointe.AVANT_INTERVENTION);
                    piece.setDateAjout(signalement.getDateCreation());
                    pieceJointeDAO.insert(piece, idTentative);
                }
                stockage.promouvoir(idTentative);
            }

            commitEmis = true;
            try {
                connection.commit();
            } catch (SQLException commitFailure) {
                if (heartbeat != null) heartbeat.close();
                if (idTentative != null) {
                    try {
                        stockage.marquerCommitIncertain(idTentative);
                    } catch (IOException | RuntimeException markFailure) {
                        commitFailure.addSuppressed(markFailure);
                        journal.accept("ERREUR commit incertain ; manifeste non confirmé ; idTentative="
                                + idTentative);
                    }
                }

                boolean rollbackConfirme = rollback(connection, commitFailure);
                boolean nettoyageAutorise = rollbackConfirme;
                if (!rollbackConfirme) {
                    invaliderConnexion(connection, commitFailure);
                    verrouMysqlDetenu = false;
                }
                if (verrouMysqlDetenu && rollbackConfirme) {
                    if (!libererVerrouMysql(connection, idTentative)) {
                        invaliderConnexion(connection, commitFailure);
                        nettoyageAutorise = false;
                    }
                    verrouMysqlDetenu = false;
                }
                transactionDemarree = false;
                fermerConnexion(connection, commitFailure);
                return verifierResultatCommitIncertain(
                        demande, acteur, signalement, idTentative, commitFailure, nettoyageAutorise);
            }

            if (verrouMysqlDetenu) {
                if (!libererVerrouMysql(connection, idTentative)) {
                    SQLException releaseFailure = new SQLException(
                            "COMMIT confirmé mais RELEASE_LOCK incertain.");
                    invaliderConnexion(connection, releaseFailure);
                    journal.accept("ERREUR release lock après commit confirmé ; idTentative=" + idTentative);
                }
                verrouMysqlDetenu = false;
            }
            fermerConnexion(connection, null);

            if (idTentative != null) {
                heartbeat.close();
                try {
                    stockage.finaliser(idTentative);
                } catch (IOException finalisation) {
                    journal.accept("AVERTISSEMENT finalisation différée ; idTentative=" + idTentative);
                }
            }
            return resultat(signalement, false);
        } catch (SQLException | IOException | RuntimeException e) {
            if (!commitEmis && transactionDemarree) {
                if (heartbeat != null) heartbeat.close();
                boolean rollbackConfirme = rollback(connection, e);
                if (verrouMysqlDetenu) {
                    if (!libererVerrouMysql(connection, idTentative)) {
                        invaliderConnexion(connection, e);
                        rollbackConfirme = false;
                        conserverTentative = true;
                    }
                    verrouMysqlDetenu = false;
                }
                if (rollbackConfirme && idTentative != null && !conserverTentative) {
                    nettoyerTentative(idTentative, e);
                } else if (!rollbackConfirme) {
                    invaliderConnexion(connection, e);
                    conserverTentative = true;
                }
                transactionDemarree = false;
                if (conserverTentative && idTentative != null
                        && !(e instanceof TentativeAConserverException)) {
                    throw new TentativeAConserverException(
                            "Rollback ou libération du verrou non confirmé ; fichiers conservés.", e);
                }
            }
            throw e;
        } finally {
            if (verrouMysqlDetenu) {
                if (!libererVerrouMysql(connection, idTentative)) {
                    journal.accept("ERREUR RELEASE_LOCK ; idTentative=" + idTentative);
                    invaliderConnexion(connection, null);
                }
            }
            fermerConnexion(connection, null);
        }
    }

    private ResultatCreationSignalement verifierResultatCommitIncertain(
            DemandeCreationSignalement demande,
            Utilisateur acteur,
            Signalement signalementLocal,
            UUID idTentative,
            SQLException commitFailure,
            boolean nettoyageAutorise) throws SQLException, IOException {
        Optional<Signalement> retrouve;
        try {
            retrouve = lireParOperation(demande.idOperation());
        } catch (SQLException verificationFailure) {
            commitFailure.addSuppressed(verificationFailure);
            throw new TentativeAConserverException(
                    "Résultat du COMMIT incertain. Réessayer avec le même idOperation.", commitFailure);
        }

        if (retrouve.isPresent()) {
            Signalement signalement = retrouve.get();
            try {
                verifierProprietaireRejeu(signalement, acteur, demande.codeSuivi());
                if (idTentative != null) {
                    try (Connection connection = connectionProvider.getConnection()) {
                        JdbcPieceJointeDAO pieceJointeDAO = new JdbcPieceJointeDAO(connection);
                        List<String> cheminsManifeste = stockage.lireManifeste(idTentative).fichiers().stream()
                                .map(EntreeManifesteFichier::cleFinale).toList();
                        List<String> chemins = pieceJointeDAO.findStoragePathsBySignalementId(signalement.getId())
                                .stream().filter(cheminsManifeste::contains).toList();
                        List<String> referencesExternes =
                                pieceJointeDAO.findStoragePathsReferencedOutsideSignalement(
                                        signalement.getId(), cheminsManifeste);
                        stockage.reconcilierApresLecturePrimaire(idTentative, chemins, referencesExternes);
                    }
                }
            } catch (SQLException | IOException | RuntimeException reconciliationFailure) {
                commitFailure.addSuppressed(reconciliationFailure);
                throw new TentativeAConserverException(
                        "Signalement retrouvé mais réconciliation des fichiers non confirmée.", commitFailure);
            }
            return resultat(signalement, true);
        }

        if (idTentative != null && nettoyageAutorise) {
            try {
                ManifesteFichier manifeste = stockage.lireManifeste(idTentative);
                List<String> cheminsManifeste = manifeste.fichiers().stream()
                        .map(EntreeManifesteFichier::cleFinale).toList();
                try (Connection connection = connectionProvider.getConnection()) {
                    List<String> referencesExternes =
                            new JdbcPieceJointeDAO(connection)
                                    .findStoragePathsReferencedOutsideSignalement(null, cheminsManifeste);
                    stockage.reconcilierApresLecturePrimaire(
                            idTentative, List.of(), referencesExternes);
                }
            } catch (SQLException | IOException | RuntimeException cleanupFailure) {
                commitFailure.addSuppressed(cleanupFailure);
                throw new TentativeAConserverException(
                        "Nettoyage après COMMIT incertain non confirmé ; tentative conservée.", commitFailure);
            }
        } else if (idTentative != null) {
            throw new TentativeAConserverException(
                    "Résultat SQL non confirmé ; fichiers conservés pour réconciliation.", commitFailure);
        }
        throw new SQLException(
                "Aucun signalement retrouvé après le COMMIT incertain. Réessayer avec le même idOperation.",
                commitFailure);
    }

    private Optional<Signalement> lireParOperation(UUID idOperation) throws SQLException {
        try (Connection connection = connectionProvider.getConnection()) {
            return new JdbcSignalementDAO(connection).findByOperationId(idOperation);
        }
    }

    private void verifierProprietaireRejeu(
            Signalement existant, Utilisateur acteur, String codeSuivi) throws SQLException {
        if (existant.isCreeAnonymement()) {
            if (codeSuivi == null || !codeSuivi.trim().toUpperCase(java.util.Locale.ROOT)
                    .matches(REGEX_CODE_SUIVI)) {
                throw new SecurityException("Accès au signalement non confirmé.");
            }
            Optional<String> hash = lireHashCodeSuivi(existant.getReference());
            if (hash.isEmpty()) throw new SecurityException("Accès au signalement non confirmé.");
            byte[] fourni = empreinteCodeSuivi(codeSuivi);
            byte[] stocke;
            try {
                stocke = HexFormat.of().parseHex(hash.get());
            } catch (IllegalArgumentException e) {
                throw new SQLException("Empreinte de code de suivi invalide en base.", e);
            }
            if (!MessageDigest.isEqual(fourni, stocke)) {
                throw new SecurityException("Accès au signalement non confirmé.");
            }
            return;
        }

        if (!(acteur instanceof Citoyen citoyen) || !acteur.isActif()
                || citoyen.getId() <= 0 || existant.getCitoyenLie() == null
                || existant.getCitoyenLie().getId() != citoyen.getId()) {
            throw new SecurityException("Accès au signalement non confirmé.");
        }
    }

    private Optional<String> lireHashCodeSuivi(String reference) throws SQLException {
        try (Connection connection = connectionProvider.getConnection()) {
            return new JdbcSignalementDAO(connection).findTrackingCodeHashByReference(reference);
        }
    }

    private void completerPromotionRejeu(Signalement existant) throws SQLException, IOException {
        for (UUID idTentative : stockage.listerTentatives()) {
            ManifesteFichier manifeste;
            try {
                manifeste = stockage.lireManifeste(idTentative);
            } catch (IOException lecture) {
                journal.accept("AVERTISSEMENT manifeste illisible pendant rejeu ; idTentative=" + idTentative);
                continue;
            }
            if (!manifeste.idOperation().equals(existant.getIdOperation())) continue;

            Optional<VerrouTentative> verrou = stockage.essayerVerrouillerTentative(idTentative);
            if (verrou.isEmpty()) continue;
            try (VerrouTentative ignored = verrou.get();
                 Connection connection = connectionProvider.getConnection()) {
                if (!acquerirVerrouMysql(connection, idTentative)) continue;
                try {
                    Optional<Signalement> courant =
                            new JdbcSignalementDAO(connection).findByOperationId(existant.getIdOperation());
                    if (courant.isEmpty()) continue;
                    JdbcPieceJointeDAO pieceJointeDAO = new JdbcPieceJointeDAO(connection);
                    List<String> cheminsManifeste = manifeste.fichiers().stream()
                            .map(EntreeManifesteFichier::cleFinale).toList();
                    long signalementId = courant.get().getId();
                    List<String> chemins = pieceJointeDAO.findStoragePathsBySignalementId(signalementId)
                            .stream().filter(cheminsManifeste::contains).toList();
                    List<String> referencesExternes =
                            pieceJointeDAO.findStoragePathsReferencedOutsideSignalement(
                                    signalementId, cheminsManifeste);
                    stockage.reconcilierApresLecturePrimaire(idTentative, chemins, referencesExternes);
                } finally {
                    if (!libererVerrouMysql(connection, idTentative)) {
                        invaliderConnexion(connection, null);
                    }
                }
            }
        }
    }

    private void validerDonnees(DemandeCreationSignalement demande, Utilisateur acteur) {
        if (demande.titre() == null || demande.titre().isBlank() || demande.titre().trim().length() > 150) {
            throw new IllegalArgumentException("Le titre est obligatoire et limité à 150 caractères.");
        }
        if (demande.description() == null || demande.description().isBlank()) {
            throw new IllegalArgumentException("La description est obligatoire.");
        }
        if (demande.typeProbleme() == null) throw new IllegalArgumentException("Le type de problème est obligatoire.");
        if (demande.latitude() == null || demande.longitude() == null
                || demande.latitude().compareTo(java.math.BigDecimal.valueOf(-90)) < 0
                || demande.latitude().compareTo(java.math.BigDecimal.valueOf(90)) > 0
                || demande.longitude().compareTo(java.math.BigDecimal.valueOf(-180)) < 0
                || demande.longitude().compareTo(java.math.BigDecimal.valueOf(180)) > 0) {
            throw new IllegalArgumentException("Coordonnées WGS 84 invalides.");
        }
        if (demande.adresse() != null && demande.adresse().length() > 255) {
            throw new IllegalArgumentException("L'adresse est limitée à 255 caractères.");
        }
        if (demande.idZoneManuelle() != null && demande.idZoneManuelle() <= 0) {
            throw new IllegalArgumentException("Identifiant de zone manuelle invalide.");
        }
        if (acteur != null && (!(acteur instanceof Citoyen) || !acteur.isActif() || acteur.getId() <= 0)) {
            throw new SecurityException("Seul un citoyen actif peut créer un signalement depuis une session.");
        }
        if (demande.creeAnonymement()) {
            if (demande.codeSuivi() == null
                    || !demande.codeSuivi().trim().toUpperCase(java.util.Locale.ROOT).matches(REGEX_CODE_SUIVI)) {
                throw new IllegalArgumentException("Le code anonyme doit contenir 20 caractères Base32.");
            }
        } else if (!(acteur instanceof Citoyen) || demande.codeSuivi() != null) {
            throw new SecurityException("Un signalement non anonyme exige une session Citoyen et aucun code anonyme.");
        }
    }

    private Signalement construireSignalement(
            DemandeCreationSignalement demande,
            Utilisateur acteur,
            model.geographie.ZoneGeographique zone,
            Priorite prioriteSuggeree) {
        Signalement signalement = new Signalement();
        signalement.setIdOperation(demande.idOperation());
        signalement.setReference("CT-" + UUID.randomUUID());
        signalement.setTitre(demande.titre().trim());
        signalement.setDescription(demande.description().trim());
        signalement.setTypeProbleme(demande.typeProbleme());
        signalement.setLatitude(demande.latitude());
        signalement.setLongitude(demande.longitude());
        signalement.setAdresse(demande.adresse() == null ? null : demande.adresse().trim());
        signalement.setZone(zone);
        signalement.setPrioriteSuggeree(prioriteSuggeree);
        signalement.setPriorite(null);
        signalement.setStatut(StatutSignalement.EN_ATTENTE_VALIDATION);
        signalement.setCreeAnonymement(demande.creeAnonymement());
        signalement.setCitoyenLie(demande.creeAnonymement() ? null : (Citoyen) acteur);
        if (demande.creeAnonymement()) {
            signalement.setCodeSuivi(demande.codeSuivi().trim().toUpperCase(java.util.Locale.ROOT));
        }
        return signalement;
    }

    private List<ReponseQuestionnaire> copierReponses(
            List<ReponseQuestionnaire> source, String version, Signalement signalement) {
        List<ReponseQuestionnaire> copies = new ArrayList<>();
        for (ReponseQuestionnaire entree : source) {
            ReponseQuestionnaire copie = new ReponseQuestionnaire();
            copie.setCodeQuestion(entree.getCodeQuestion());
            copie.setValeurReponse(entree.getValeurReponse());
            copie.setVersionDefinition(version);
            copie.setDateReponse(LocalDateTime.now());
            copie.setSignalement(signalement);
            copies.add(copie);
        }
        return copies;
    }

    private List<FichierEntrant> validerFichiers(List<FichierEntrant> entrants) throws IOException {
        if (entrants == null || entrants.isEmpty()) return List.of();
        List<FichierEntrant> valides = new ArrayList<>();
        try {
            for (FichierEntrant entrant : entrants) {
                valides.add(ValidateurFichierPieceJointe.valider(entrant));
            }
            return List.copyOf(valides);
        } catch (IOException | RuntimeException e) {
            fermerFlux(valides, e);
            fermerFlux(entrants, e);
            throw e;
        }
    }

    private void nettoyerTentative(UUID idTentative, Throwable cause) {
        try {
            stockage.abandonner(idTentative);
        } catch (IOException | RuntimeException nettoyage) {
            if (cause != null) cause.addSuppressed(nettoyage);
            journal.accept("AVERTISSEMENT nettoyage différé ; idTentative=" + idTentative);
        }
    }

    private boolean estEtatCommitIncertain(UUID idTentative) {
        try {
            return stockage.lireManifeste(idTentative).etat()
                    == service.stockage.EtatManifesteFichier.COMMIT_INCERTAIN;
        } catch (IOException e) {
            return true; // Manifeste illisible : aucune suppression compensatoire.
        }
    }

    private static boolean estViolationUnique(SQLException exception) {
        for (SQLException courant = exception; courant != null; courant = courant.getNextException()) {
            if ("23000".equals(courant.getSQLState()) && courant.getErrorCode() == 1062) return true;
            if (courant instanceof SQLIntegrityConstraintViolationException
                    && "23000".equals(courant.getSQLState())) return true;
        }
        return false;
    }

    private boolean acquerirVerrouMysql(Connection connection, UUID idTentative) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
            statement.setString(1, PREFIXE_VERROU + idTentative);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1 && !rs.wasNull();
            }
        } catch (SQLException e) {
            try { connection.abort(Runnable::run); }
            catch (SQLException abortFailure) { e.addSuppressed(abortFailure); }
            throw e;
        }
    }

    private boolean libererVerrouMysql(Connection connection, UUID idTentative) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, PREFIXE_VERROU + idTentative);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1 && !rs.wasNull();
            }
        } catch (SQLException e) {
            journal.accept("ERREUR RELEASE_LOCK ; idTentative=" + idTentative);
            return false;
        }
    }

    private boolean rollback(Connection connection, Throwable cause) {
        try {
            connection.rollback();
            return true;
        } catch (SQLException rollbackFailure) {
            if (cause != null) cause.addSuppressed(rollbackFailure);
            return false;
        }
    }

    private void invaliderConnexion(Connection connection, Throwable cause) {
        try {
            connection.abort(Runnable::run);
        } catch (SQLException abortFailure) {
            if (cause != null) cause.addSuppressed(abortFailure);
            journal.accept("ERREUR abort connexion JDBC ; fermeture de session non confirmée");
        }
    }

    private void fermerConnexion(Connection connection, Throwable cause) {
        try {
            connection.close();
        } catch (SQLException closeFailure) {
            if (cause != null) cause.addSuppressed(closeFailure);
            else journal.accept("AVERTISSEMENT fermeture connexion JDBC échouée");
        }
    }

    private static byte[] empreinteCodeSuivi(String code) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(code.trim().toUpperCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible.", e);
        }
    }

    private static ResultatCreationSignalement resultat(Signalement signalement, boolean dejaCree) {
        return new ResultatCreationSignalement(
                signalement.getId(), signalement.getReference(), dejaCree, signalement.isCreeAnonymement());
    }

    private static void fermerFlux(List<FichierEntrant> fichiers, Throwable cause) {
        if (fichiers == null) return;
        for (FichierEntrant fichier : fichiers) {
            if (fichier == null || fichier.contenu() == null) continue;
            try {
                fichier.contenu().close();
            } catch (IOException e) {
                if (cause != null) cause.addSuppressed(e);
            }
        }
    }
}
