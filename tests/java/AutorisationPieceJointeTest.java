import model.enums.CategoriePieceJointe;
import model.enums.StatutIntervention;
import model.intervention.Affectation;
import model.intervention.Intervention;
import model.signalement.Signalement;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import service.AutorisationPieceJointe;
import java.util.List;

public final class AutorisationPieceJointeTest {
    public static void main(String[] args) {
        Citoyen owner = citoyen(10), other = citoyen(11);
        Signalement linked = signalement(100, owner);
        Signalement anonymous = signalement(101, null);
        assert AutorisationPieceJointe.peutConsulterSignalement(owner, linked, List.of());
        assert !AutorisationPieceJointe.peutConsulterSignalement(other, linked, List.of());
        assert !AutorisationPieceJointe.peutConsulterSignalement(owner, anonymous, List.of());

        Agent responsible = agent(20), otherAgent = agent(21);
        Intervention intervention = intervention(200, responsible);
        assert AutorisationPieceJointe.peutConsulterSignalement(
                responsible, linked, List.of(intervention));
        assert !AutorisationPieceJointe.peutConsulterSignalement(
                otherAgent, linked, List.of(intervention));
        assert AutorisationPieceJointe.peutConsulterIntervention(responsible, linked, intervention);
        assert !AutorisationPieceJointe.peutConsulterIntervention(otherAgent, linked, intervention);
        assert AutorisationPieceJointe.peutConsulterIntervention(owner, linked, intervention);
        assert !AutorisationPieceJointe.peutConsulterIntervention(other, linked, intervention);
        // Téléchargement : contrôle exact de l'intervention lorsqu'elle est liée au fichier.
        assert AutorisationPieceJointe.peutTelecharger(responsible, linked, intervention, List.of());
        assert !AutorisationPieceJointe.peutTelecharger(otherAgent, linked, intervention, List.of());
        assert AutorisationPieceJointe.peutTelecharger(owner, linked, intervention, List.of());
        assert !AutorisationPieceJointe.peutTelecharger(other, linked, intervention, List.of());
        assert AutorisationPieceJointe.peutTelecharger(responsible, linked, null, List.of(intervention));
        assert !AutorisationPieceJointe.peutTelecharger(otherAgent, linked, null, List.of(intervention));
        assert AutorisationPieceJointe.peutTelecharger(owner, linked, null, List.of());
        assert !AutorisationPieceJointe.peutTelecharger(other, linked, null, List.of());

        Administrateur admin = new Administrateur();
        admin.setId(30);
        assert AutorisationPieceJointe.peutConsulterSignalement(admin, anonymous, List.of());
        assert AutorisationPieceJointe.peutConsulterIntervention(admin, anonymous, intervention);
        // Ajout : citoyen propriétaire, catégories rattachées au signalement.
        assert AutorisationPieceJointe.peutAjouter(
                owner, linked, null, CategoriePieceJointe.AVANT_INTERVENTION);
        assert !AutorisationPieceJointe.peutAjouter(
                owner, linked, null, CategoriePieceJointe.AUTRE);
        assert !AutorisationPieceJointe.peutAjouter(
                other, linked, null, CategoriePieceJointe.AVANT_INTERVENTION);
        assert !AutorisationPieceJointe.peutAjouter(
                owner, anonymous, null, CategoriePieceJointe.AUTRE);
        assert !AutorisationPieceJointe.peutAjouter(
                owner, linked, intervention, CategoriePieceJointe.APRES_INTERVENTION);

        // Ajout après intervention : agent responsable + intervention terminée.
        Intervention completed = intervention(201, responsible);
        completed.setStatut(StatutIntervention.TERMINEE);
        Affectation affectation = new Affectation();
        affectation.setSignalement(linked);
        completed.setAffectation(affectation);
        assert AutorisationPieceJointe.peutAjouter(
                responsible, linked, completed, CategoriePieceJointe.APRES_INTERVENTION);
        assert !AutorisationPieceJointe.peutAjouter(
                otherAgent, linked, completed, CategoriePieceJointe.APRES_INTERVENTION);
        assert !AutorisationPieceJointe.peutAjouter(
                responsible, linked, intervention, CategoriePieceJointe.APRES_INTERVENTION);
        Intervention wrongParent = intervention(202, responsible);
        wrongParent.setStatut(StatutIntervention.TERMINEE);
        Affectation otherAffectation = new Affectation();
        otherAffectation.setSignalement(signalement(999, owner));
        wrongParent.setAffectation(otherAffectation);
        assert !AutorisationPieceJointe.peutAjouter(
                responsible, linked, wrongParent, CategoriePieceJointe.APRES_INTERVENTION);
        assert !AutorisationPieceJointe.peutAjouter(
                admin, linked, null, CategoriePieceJointe.AUTRE);
        assert !AutorisationPieceJointe.peutAjouter(
                responsible, linked, completed, CategoriePieceJointe.AUTRE);

        otherAgent.setActif(false);
        assert !AutorisationPieceJointe.peutConsulterIntervention(otherAgent, linked, intervention);
        assert !AutorisationPieceJointe.peutConsulterSignalement(null, linked, List.of());
        System.out.println("AutorisationPieceJointeTest: OK");
    }

    private static Citoyen citoyen(long id) {
        Citoyen value = new Citoyen(); value.setId(id); return value;
    }
    private static Agent agent(long id) {
        Agent value = new Agent(); value.setId(id); return value;
    }
    private static Signalement signalement(long id, Citoyen citizen) {
        Signalement value = new Signalement();
        value.setId(id); value.setCitoyenLie(citizen); return value;
    }
    private static Intervention intervention(long id, Agent agent) {
        Intervention value = new Intervention();
        value.setId(id); value.setResponsable(agent); return value;
    }
}
