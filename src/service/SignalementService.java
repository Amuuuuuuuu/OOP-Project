package service;

import dao.jdbc.JdbcHistoriqueStatutDAO;
import dao.jdbc.JdbcSignalementDAO;
import dao.jdbc.JdbcTransactionManager;
import dao.interfaces.HistoriqueStatutDAO;
import dao.interfaces.SignalementDAO;
import model.interfaces.Validable;
import model.signalement.HistoriqueStatut;
import model.signalement.Signalement;
import model.utilisateur.Administrateur;
import model.utilisateur.Utilisateur;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Orchestre les décisions administratives sur les signalements.
 *
 * Le Model porte les règles de validation métier via Validable.
 * Le Service contrôle l'autorisation et garantit l'atomicité entre
 * la modification du statut et l'écriture de l'historique.
 */
public final class SignalementService {
    private final JdbcTransactionManager transactionManager;

    public SignalementService() {
        this(new JdbcTransactionManager());
    }

    public SignalementService(JdbcTransactionManager transactionManager) {
        this.transactionManager = Objects.requireNonNull(
                transactionManager, "Le gestionnaire de transactions est obligatoire.");
    }

    /** Valide un signalement en attente, uniquement sur décision d'un Administrateur. */
    public void valider(long signalementId, Utilisateur acteur, String commentaire)
            throws SQLException {
        decider(signalementId, acteur, commentaire, true);
    }

    /** Rejette un signalement en attente, uniquement sur décision d'un Administrateur. */
    public void rejeter(long signalementId, Utilisateur acteur, String commentaire)
            throws SQLException {
        decider(signalementId, acteur, commentaire, false);
    }

    private void decider(long signalementId, Utilisateur acteur,
                         String commentaire, boolean accepter) throws SQLException {
        if (signalementId <= 0) {
            throw new IllegalArgumentException("L'identifiant du signalement doit être positif.");
        }
        if (!(acteur instanceof Administrateur)) {
            throw new SecurityException("Seul un Administrateur peut décider de valider ou rejeter un signalement.");
        }
        if (!acteur.isActif()) {
            throw new SecurityException("Un compte administrateur désactivé ne peut pas prendre de décision.");
        }
        if (acteur.getId() <= 0) {
            throw new IllegalArgumentException("L'administrateur doit posséder un identifiant persistant.");
        }

        transactionManager.executeInTransaction(connection -> {
            SignalementDAO signalementDAO = new JdbcSignalementDAO(connection);
            HistoriqueStatutDAO historiqueDAO = new JdbcHistoriqueStatutDAO(connection);

            Signalement signalement = signalementDAO.findByIdForUpdate(signalementId)
                    .orElseThrow(() -> new SQLException(
                            "Signalement introuvable : " + signalementId));

            // L'interface Validable expose le contrat métier sans coupler
            // l'orchestration à une implémentation concrète supplémentaire.
            Validable validable = signalement;
            if (!validable.peutEtreValide()) {
                throw new IllegalStateException(
                        "Ce signalement n'est plus en attente de validation.");
            }

            var ancienStatut = signalement.getStatut();
            if (accepter) {
                validable.valider();
            } else {
                validable.rejeter();
            }

            LocalDateTime dateDecision = signalement.getDateDecision();
            signalementDAO.updateStatus(
                    signalementId, signalement.getStatut(), dateDecision);

            HistoriqueStatut historique = new HistoriqueStatut();
            historique.setSignalement(signalement);
            historique.setAncienStatut(ancienStatut);
            historique.setNouveauStatut(signalement.getStatut());
            historique.setDateModification(dateDecision);
            historique.setActeur(acteur);
            historique.setCommentaire(normaliserCommentaire(commentaire));
            historiqueDAO.insert(historique);
            return null;
        });
    }

    private static String normaliserCommentaire(String commentaire) {
        if (commentaire == null) {
            return null;
        }
        String valeur = commentaire.trim();
        return valeur.isEmpty() ? null : valeur;
    }
}
