package service;

import model.intervention.Intervention;
import model.signalement.Signalement;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import model.utilisateur.Utilisateur;

import java.util.List;

/**
 * Règles d'accès en lecture aux pièces jointes, fondées sur les associations
 * métier persistées dans CiviTrack.
 *
 * Les signalements anonymes ne sont pas accessibles par simple appartenance
 * citoyenne; leur consultation nécessite le mécanisme distinct de code de suivi.
 */
public final class AutorisationPieceJointe {
    private AutorisationPieceJointe() {
    }

    public static boolean peutConsulterSignalement(
            Utilisateur acteur, Signalement signalement, List<Intervention> interventions) {
        if (!estUtilisateurValide(acteur) || signalement == null || interventions == null) {
            return false;
        }
        if (acteur instanceof Administrateur) {
            return true;
        }
        if (acteur instanceof Citoyen citoyen) {
            return signalement.getCitoyenLie() != null
                    && signalement.getCitoyenLie().getId() == citoyen.getId();
        }
        if (acteur instanceof Agent agent) {
            return interventions.stream().anyMatch(intervention ->
                    intervention != null
                            && intervention.getResponsable() != null
                            && intervention.getResponsable().getId() == agent.getId());
        }
        return false;
    }

    public static boolean peutConsulterIntervention(
            Utilisateur acteur, Signalement signalement, Intervention intervention) {
        if (!estUtilisateurValide(acteur) || signalement == null || intervention == null) {
            return false;
        }
        if (acteur instanceof Administrateur) {
            return true;
        }
        if (acteur instanceof Citoyen citoyen) {
            return signalement.getCitoyenLie() != null
                    && signalement.getCitoyenLie().getId() == citoyen.getId();
        }
        if (acteur instanceof Agent agent) {
            return intervention.getResponsable() != null
                    && intervention.getResponsable().getId() == agent.getId();
        }
        return false;
    }

    private static boolean estUtilisateurValide(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.isActif() && utilisateur.getId() > 0;
    }
}
