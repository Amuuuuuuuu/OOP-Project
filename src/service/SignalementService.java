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

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Orchestre les décisions administratives sur les signalements.
 *
 * L'identité de l'acteur provient du contexte d'authentification côté serveur,
 * jamais d'un paramètre fourni par l'appelant ou par l'interface cliente.
 * Le Model porte les règles métier via Validable et le Service garantit
 * l'atomicité entre la modification du statut et l'écriture de l'historique.
 */
public final class SignalementService {
    private final JdbcTransactionManager transactionManager;
    private final ContexteAuthentification contexteAuthentification;

    public SignalementService(ContexteAuthentification contexteAuthentification) {
        this(contexteAuthentification, new JdbcTransactionManager());
    }

    public SignalementService(ContexteAuthentification contexteAuthentification,
                              JdbcTransactionManager transactionManager) {
        this.contexteAuthentification = Objects.requireNonNull(
                contexteAuthentification, "Le contexte d'authentification est obligatoire.");
        this.transactionManager = Objects.requireNonNull(
                transactionManager, "Le gestionnaire de transactions est obligatoire.");
    }

    /** Valide un signalement en attente, uniquement sur décision de l'Administrateur connecté. */
    public void valider(long signalementId, String commentaire) throws SQLException {
        decider(signalementId, commentaire, true);
    }

    /** Rejette un signalement en attente, uniquement sur décision de l'Administrateur connecté. */
    public void rejeter(long signalementId, String commentaire) throws SQLException {
        decider(signalementId, commentaire, false);
    }

    private void decider(long signalementId, String commentaire, boolean accepter)
            throws SQLException {
        if (signalementId <= 0) {
            throw new IllegalArgumentException("L'identifiant du signalement doit être positif.");
        }

        Optional<Utilisateur> utilisateurConnecte =
                contexteAuthentification.getUtilisateurConnecte();
        if (utilisateurConnecte == null) {
            throw new IllegalStateException(
                    "Le contexte d'authentification a retourné un résultat nul.");
        }
        Utilisateur acteur = utilisateurConnecte.orElseThrow(
                () -> new SecurityException("Une session authentifiée est obligatoire."));

        if (!(acteur instanceof Administrateur)) {
            throw new SecurityException(
                    "Seul un Administrateur connecté peut décider de valider ou rejeter un signalement.");
        }
        if (!acteur.isActif()) {
            throw new SecurityException(
                    "Un compte administrateur désactivé ne peut pas prendre de décision.");
        }
        if (acteur.getId() <= 0) {
            throw new IllegalArgumentException(
                    "L'administrateur connecté doit posséder un identifiant persistant.");
        }

        transactionManager.executeInTransaction(connection -> {
            SignalementDAO signalementDAO = new JdbcSignalementDAO(connection);
            HistoriqueStatutDAO historiqueDAO = new JdbcHistoriqueStatutDAO(connection);

            Signalement signalement = signalementDAO.findByIdForUpdate(signalementId)
                    .orElseThrow(() -> new SQLException(
                            "Signalement introuvable : " + signalementId));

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
