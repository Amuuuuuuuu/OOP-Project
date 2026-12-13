import model.utilisateur.Citoyen;
import model.utilisateur.Agent;
import model.utilisateur.Administrateur;
import service.ContexteAuthentification;
import service.SignalementService;

import java.util.Optional;

/** Vérifie que les décisions utilisent l'identité de la session côté serveur. */
public final class SignalementServiceAuthorizationTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Citoyen citizen = new Citoyen();
        citizen.setId(10);
        SignalementService citizenService = serviceFor(citizen);
        expect(SecurityException.class, () -> citizenService.valider(1, "Décision"),
                "a citizen cannot validate a signalement");

        Agent agent = new Agent();
        agent.setId(11);
        SignalementService agentService = serviceFor(agent);
        expect(SecurityException.class, () -> agentService.rejeter(1, "Décision"),
                "an agent cannot reject a signalement");

        Administrateur disabledAdmin = new Administrateur();
        disabledAdmin.setId(12);
        disabledAdmin.desactiverCompte();
        SignalementService disabledAdminService = serviceFor(disabledAdmin);
        expect(SecurityException.class, () -> disabledAdminService.valider(1, null),
                "a disabled administrator cannot decide");

        SignalementService anonymousService = new SignalementService(
                Optional::<model.utilisateur.Utilisateur>empty);
        expect(SecurityException.class, () -> anonymousService.valider(1, null),
                "an unauthenticated session cannot decide");

        expect(IllegalArgumentException.class,
                () -> anonymousService.valider(0, null),
                "invalid signalement identifier is rejected before session lookup");

        expect(NullPointerException.class,
                () -> new SignalementService(null),
                "authentication context is mandatory");

        System.out.println("Signalement service authentication tests passed: "
                + assertions + " assertions.");
    }

    private static SignalementService serviceFor(model.utilisateur.Utilisateur utilisateur) {
        ContexteAuthentification contexte = () -> Optional.of(utilisateur);
        return new SignalementService(contexte);
    }

    private static void expect(Class<? extends Throwable> expected,
                               ThrowingAction action, String message) throws Exception {
        assertions++;
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw new AssertionError(message + ": unexpected " + actual, actual);
        }
        throw new AssertionError(message + ": expected " + expected.getSimpleName());
    }

    @FunctionalInterface
    private interface ThrowingAction { void run() throws Exception; }
}
