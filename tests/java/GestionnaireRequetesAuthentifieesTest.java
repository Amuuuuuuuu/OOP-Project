package service.authentification;

import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.ContexteAuthentification;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/** Tests de la frontière d'exécution des requêtes Backend authentifiées. */
public final class GestionnaireRequetesAuthentifieesTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Citoyen citoyen = new Citoyen();
        citoyen.setId(73);
        citoyen.setEmail("citoyen@example.test");
        FakeUtilisateurDAO dao = new FakeUtilisateurDAO(citoyen);
        GestionnaireSessions sessions = new GestionnaireSessions(
                dao, Duration.ofHours(8), Clock.fixed(
                Instant.parse("2026-12-13T18:00:00Z"), ZoneOffset.UTC),
                new java.security.SecureRandom());
        GestionnaireRequetesAuthentifiees requetes =
                new GestionnaireRequetesAuthentifiees(sessions);
        SessionAuthentification session = sessions.creerSession(citoyen);
        ContexteAuthentification contexte = sessions;

        check(throwsSecurity(() -> requetes.executer(null, () -> {
            throw new AssertionError("operation must not run without a token");
        })), "missing token is rejected before executing the operation");
        check(throwsSecurity(() -> requetes.executer("unknown-token", () -> null)),
                "unknown token is rejected");
        check(contexte.getUtilisateurConnecte().isEmpty(),
                "rejected requests do not leak an authenticated identity");

        String result = requetes.executer(session.getJeton(), () -> {
            check(contexte.getUtilisateurConnecte().orElseThrow().getId() == 73,
                    "handler sees identity loaded from the server-side session");
            return "request-ok";
        });
        check("request-ok".equals(result), "handler result is returned unchanged");
        check(contexte.getUtilisateurConnecte().isEmpty(),
                "request context is cleared after successful execution");

        IllegalStateException expected = new IllegalStateException("handler failure");
        try {
            requetes.executer(session.getJeton(), () -> {
                check(contexte.getUtilisateurConnecte().isPresent(),
                        "identity is active while handler runs");
                throw expected;
            });
            throw new AssertionError("handler exception should propagate");
        } catch (IllegalStateException actual) {
            check(actual == expected, "original handler exception propagates unchanged");
        }
        check(contexte.getUtilisateurConnecte().isEmpty(),
                "request context is cleared after handler failure");

        AtomicBoolean ran = new AtomicBoolean(false);
        citoyen.desactiverCompte();
        check(throwsSecurity(() -> requetes.executer(session.getJeton(), () -> {
            ran.set(true);
            return null;
        })), "disabled account cannot execute an authenticated request");
        check(!ran.get(), "handler is not invoked for a disabled account");
        check(contexte.getUtilisateurConnecte().isEmpty(),
                "disabled-account rejection leaves no request identity");

        System.out.println("Authenticated request lifecycle tests passed: "
                + assertions + " assertions.");
    }

    private static boolean throwsSecurity(CheckedAction action) throws Exception {
        try { action.run(); return false; }
        catch (SecurityException expected) { return true; }
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface CheckedAction { void run() throws Exception; }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        FakeUtilisateurDAO(Utilisateur user) { this.user = user; }
        public Optional<Utilisateur> findById(long id) throws SQLException {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        public Optional<Utilisateur> findByEmail(String email) throws SQLException {
            return email.equals(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        public long insertCitoyen(Citoyen citizen) throws SQLException { throw new UnsupportedOperationException(); }
        public long createEmploye(Employe employee) throws SQLException { throw new UnsupportedOperationException(); }
        public void updateProfile(Utilisateur utilisateur) throws SQLException { throw new UnsupportedOperationException(); }
        public void updatePasswordHash(long id, String hash) throws SQLException { throw new UnsupportedOperationException(); }
        public void updateActiveStatus(long id, boolean actif) throws SQLException { throw new UnsupportedOperationException(); }
    }
}
