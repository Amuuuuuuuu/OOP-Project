package service;

import model.enums.CategoriePieceJointe;
import model.enums.StatutIntervention;
import model.intervention.Intervention;
import model.signalement.Signalement;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import model.utilisateur.Utilisateur;

import java.util.List;

/** Règles d'accès en lecture aux pièces jointes fondées sur les relations métier. */
public final class AutorisationPieceJointe {
    private AutorisationPieceJointe() {
    }

    public static boolean peutConsulterSignalement(
            Utilisateur acteur, Signalement signalement, List<Intervention> interventions) {
        if (!estUtilisateurValide(acteur) || signalement == null || interventions == null) {
            return false;
        }
        if (acteur instanceof Administrateur) return true;
        if (acteur instanceof Citoyen citoyen) {
            return signalement.getCitoyenLie() != null
                    && signalement.getCitoyenLie().getId() == citoyen.getId();
        }
        if (acteur instanceof Agent agent) {
            return interventions.stream().anyMatch(intervention ->
                    intervention != null && intervention.getResponsable() != null
                            && intervention.getResponsable().getId() == agent.getId());
        }
        return false;
    }

    public static boolean peutConsulterIntervention(
            Utilisateur acteur, Signalement signalement, Intervention intervention) {
        if (!estUtilisateurValide(acteur) || signalement == null || intervention == null) {
            return false;
        }
        if (acteur instanceof Administrateur) return true;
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


    /**
     * Vérifie le droit de télécharger une pièce jointe précise.
     * Si elle est liée à une intervention, l'agent doit en être le responsable.
     * Sinon, les règles de consultation du signalement s'appliquent.
     */
    public static boolean peutTelecharger(
            Utilisateur acteur, Signalement signalement,
            Intervention intervention, List<Intervention> interventionsDuSignalement) {
        if (intervention != null) {
            return peutConsulterIntervention(acteur, signalement, intervention);
        }
        return peutConsulterSignalement(acteur, signalement, interventionsDuSignalement);
    }

    /**
     * Autorise l'ajout d'une pièce jointe sur un signalement existant.
     * Le citoyen lié peut ajouter des éléments au dossier hors catégorie
     * APRES_INTERVENTION. Un agent ne peut ajouter que les preuves de
     * l'intervention qu'il a personnellement terminée.
     *
     * Les photos d'une création anonyme suivent le workflow de création
     * (code de suivi vérifié) et ne passent pas par cette opération.
     */
    public static boolean peutAjouter(
            Utilisateur acteur,
            Signalement signalement,
            Intervention intervention,
            CategoriePieceJointe categorie) {
        if (!estUtilisateurValide(acteur) || signalement == null || categorie == null) {
            return false;
        }

        if (acteur instanceof Citoyen citoyen) {
            boolean proprietaire = signalement.getCitoyenLie() != null
                    && signalement.getCitoyenLie().getId() == citoyen.getId();
            return proprietaire
                    && intervention == null
                    && categorie == CategoriePieceJointe.AVANT_INTERVENTION;
        }

        if (acteur instanceof Agent agent) {
            return categorie == CategoriePieceJointe.APRES_INTERVENTION
                    && intervention != null
                    && intervention.getResponsable() != null
                    && intervention.getResponsable().getId() == agent.getId()
                    && intervention.getStatut() == StatutIntervention.TERMINEE
                    && intervention.getAffectation() != null
                    && intervention.getAffectation().getSignalement() != null
                    && intervention.getAffectation().getSignalement().getId() == signalement.getId();
        }

        // AUTRE et l'ajout par Administrateur ne sont pas définis par les Use Cases.
        return false;
    }

    private static boolean estUtilisateurValide(Utilisateur utilisateur) {
        return utilisateur != null && utilisateur.isActif() && utilisateur.getId() > 0;
    }
}
