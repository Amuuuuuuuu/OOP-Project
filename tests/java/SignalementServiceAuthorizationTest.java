import model.utilisateur.Citoyen;
import model.utilisateur.Agent;
import model.utilisateur.Administrateur;
import service.SignalementService;

/** Vérifie que les décisions sur un signalement sont réservées à l'Administrateur. */
public final class SignalementServiceAuthorizationTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        SignalementService service = new SignalementService();

        Citoyen citizen = new Citoyen();
        citizen.setId(10);
        expect(SecurityException.class, () -> service.valider(1, citizen, "Décision"),
                "a citizen cannot validate a signalement");

        Agent agent = new Agent();
        agent.setId(11);
        expect(SecurityException.class, () -> service.rejeter(1, agent, "Décision"),
                "an agent cannot reject a signalement");

        Administrateur disabledAdmin = new Administrateur();
        disabledAdmin.setId(12);
        disabledAdmin.desactiverCompte();
        expect(SecurityException.class, () -> service.valider(1, disabledAdmin, null),
                "a disabled administrator cannot decide");

        expect(IllegalArgumentException.class, () -> service.valider(0, new Citoyen(), null),
                "invalid signalement identifier is rejected");

        System.out.println("Signalement service authorization tests passed: " + assertions + " assertions.");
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
