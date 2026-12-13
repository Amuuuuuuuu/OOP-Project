import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.authentification.GestionnaireSessions;
import service.authentification.SessionAuthentification;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** Tests du cycle de vie des sessions et du contexte d'identité côté serveur. */
public final class GestionnaireSessionsTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-13T12:00:00Z"));
        Citoyen citizen = new Citoyen();
        citizen.setId(42);
        citizen.setEmail("citoyen@example.test");
        FakeUtilisateurDAO dao = new FakeUtilisateurDAO(citizen);
        GestionnaireSessions gestionnaire = new GestionnaireSessions(
                dao, Duration.ofMinutes(30), clock, new java.security.SecureRandom());

        SessionAuthentification session = gestionnaire.creerSession(citizen);
        check(session.getJeton().length() >= 40, "session token has sufficient entropy encoding");
        check(session.getExpireLe().equals(clock.instant().plus(Duration.ofMinutes(30))),
                "session has configured fixed expiration");
        check(gestionnaire.getUtilisateurConnecte().isEmpty(),
                "no identity is exposed outside a request scope");

        try (GestionnaireSessions.ContexteActif ignored =
                     gestionnaire.activerSession(session.getJeton()).orElseThrow()) {
            check(gestionnaire.getUtilisateurConnecte().orElseThrow().getId() == 42,
                    "valid session resolves server-side identity");
        }
        check(gestionnaire.getUtilisateurConnecte().isEmpty(),
                "closing request scope clears identity");

        AtomicReference<Boolean> isolated = new AtomicReference<>(false);
        Thread otherThread = new Thread(() ->
                isolated.set(gestionnaire.getUtilisateurConnecte().isEmpty()));
        otherThread.start();
        otherThread.join();
        check(Boolean.TRUE.equals(isolated.get()), "request identity is isolated by thread");

        try (GestionnaireSessions.ContexteActif ignored =
                     gestionnaire.activerSession(session.getJeton()).orElseThrow()) {
            citizen.desactiverCompte();
            check(gestionnaire.activerSession(session.getJeton()).isEmpty(),
                    "disabled account cannot reactivate an existing session");
            check(gestionnaire.getUtilisateurConnecte().orElseThrow().getId() == 42,
                    "failed nested activation does not overwrite current scope");
        }

        citizen.activerCompte();
        SessionAuthentification logoutSession = gestionnaire.creerSession(citizen);
        gestionnaire.deconnecter(logoutSession.getJeton());
        check(gestionnaire.activerSession(logoutSession.getJeton()).isEmpty(),
                "logout invalidates the session token");
        gestionnaire.deconnecter(logoutSession.getJeton());
        check(gestionnaire.activerSession("invalid-token").isEmpty(),
                "unknown token is rejected");

        SessionAuthentification expiring = gestionnaire.creerSession(citizen);
        clock.advance(Duration.ofMinutes(30));
        check(gestionnaire.activerSession(expiring.getJeton()).isEmpty(),
                "expired session is rejected at the exact expiration instant");
        gestionnaire.nettoyerSessionsExpirees();

        check(throwsIllegalArgument(() -> gestionnaire.creerSession(null)),
                "null user cannot create a session");
        check(throwsIllegalArgument(() -> new GestionnaireSessions(
                dao, Duration.ofDays(2), clock, new java.security.SecureRandom())),
                "session duration is capped at 24 hours");

        System.out.println("Session manager tests passed: " + assertions + " assertions.");
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try { action.run(); return false; }
        catch (IllegalArgumentException expected) { return true; }
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        FakeUtilisateurDAO(Utilisateur user) { this.user = user; }
        public Optional<Utilisateur> findById(long id) {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        public Optional<Utilisateur> findByEmail(String email) {
            return email.equals(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        public void updateProfile(Utilisateur utilisateur) { throw new UnsupportedOperationException(); }
        public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        MutableClock(Instant instant) { this.instant = instant; }
        void advance(Duration duration) { instant = instant.plus(duration); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }
