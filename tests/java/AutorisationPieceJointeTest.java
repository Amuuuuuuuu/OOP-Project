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

        Administrateur admin = new Administrateur();
        admin.setId(30);
        assert AutorisationPieceJointe.peutConsulterSignalement(admin, anonymous, List.of());
        assert AutorisationPieceJointe.peutConsulterIntervention(admin, anonymous, intervention);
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
