import model.intervention.Intervention;
import model.signalement.Signalement;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import service.AutorisationPieceJointe;

import java.util.List;

public final class AutorisationPieceJointeTest {
    public static void main(String[] args) {
        Citoyen proprietaire = citoyen(10);
        Citoyen autreCitoyen = citoyen(11);
        Signalement signalementLie = signalement(100, proprietaire);
        Signalement signalementAnonyme = signalement(101, null);

        assert AutorisationPieceJointe.peutConsulterSignalement(
                proprietaire, signalementLie, List.of());
        assert !AutorisationPieceJointe.peutConsulterSignalement(
                autreCitoyen, signalementLie, List.of());
        assert !AutorisationPieceJointe.peutConsulterSignalement(
                proprietaire, signalementAnonyme, List.of());

        Agent responsable = agent(20);
        Agent autreAgent = agent(21);
        Intervention intervention = intervention(200, responsable);

        assert AutorisationPieceJointe.peutConsulterSignalement(
                responsable, signalementLie, List.of(intervention));
        assert !AutorisationPieceJointe.peutConsulterSignalement(
                autreAgent, signalementLie, List.of(intervention));

        assert AutorisationPieceJointe.peutConsulterIntervention(
                responsable, signalementLie, intervention);
        assert !AutorisationPieceJointe.peutConsulterIntervention(
                autreAgent, signalementLie, intervention);
        assert AutorisationPieceJointe.peutConsulterIntervention(
                proprietaire, signalementLie, intervention);
        assert !AutorisationPieceJointe.peutConsulterIntervention(
                autreCitoyen, signalementLie, intervention);

        Administrateur administrateur = new Administrateur();
        administrateur.setId(30);
        assert AutorisationPieceJointe.peutConsulterSignalement(
                administrateur, signalementAnonyme, List.of());
        assert AutorisationPieceJointe.peutConsulterIntervention(
                administrateur, signalementAnonyme, intervention);

        autreAgent.setActif(false);
        assert !AutorisationPieceJointe.peutConsulterIntervention(
                autreAgent, signalementLie, intervention);
        assert !AutorisationPieceJointe.peutConsulterSignalement(
                null, signalementLie, List.of(intervention));

        System.out.println("AutorisationPieceJointeTest: OK");
    }

    private static Citoyen citoyen(long id) {
        Citoyen citoyen = new Citoyen();
        citoyen.setId(id);
        return citoyen;
    }

    private static Agent agent(long id) {
        Agent agent = new Agent();
        agent.setId(id);
        return agent;
    }

    private static Signalement signalement(long id, Citoyen citoyen) {
        Signalement signalement = new Signalement();
        signalement.setId(id);
        signalement.setCitoyenLie(citoyen);
        return signalement;
    }

    private static Intervention intervention(long id, Agent responsable) {
        Intervention intervention = new Intervention();
        intervention.setId(id);
        intervention.setResponsable(responsable);
        return intervention;
    }
}
