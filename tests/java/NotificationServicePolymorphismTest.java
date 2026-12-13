import dao.interfaces.NotificationDAO;
import dao.interfaces.UtilisateurDAO;
import model.enums.CanalNotification;
import model.enums.StatutEnvoi;
import model.enums.TypeNotification;
import model.intervention.Service;
import model.notification.Notification;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.NotificationService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Tests ciblés du polymorphisme et de l'isolation des notifications par session. */
public final class NotificationServicePolymorphismTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        testCitizenPreferencesAreAppliedPolymorphically();
        testInheritedBehaviorForAgent();
        testNotificationReadsRestoreRealSubtype();
        testNotificationReadsRequireAuthenticatedContext();
        System.out.println("Notification service tests passed: " + assertions + " assertions.");
    }

    private static void testCitizenPreferencesAreAppliedPolymorphically() throws Exception {
        Citoyen citizen = citizen(10);
        FakeUtilisateurDAO users = new FakeUtilisateurDAO(citizen);
        FakeNotificationDAO notifications = new FakeNotificationDAO();
        NotificationService service = new NotificationService(notifications, users, () -> Optional.of(citizen));

        Notification email = notificationFor(10, CanalNotification.EMAIL);
        expect(IllegalStateException.class, () -> service.creerNotification(email),
                "disabled citizen email preference is enforced");
        check(notifications.insertCalls == 0, "rejected channel is not persisted");

        Notification inApp = notificationFor(10, CanalNotification.APPLICATION);
        long id = service.creerNotification(inApp);
        check(id == 501, "accepted citizen notification is persisted");
        check(notifications.insertCalls == 1, "accepted channel reaches the DAO");
        check(inApp.getDestinataire() instanceof Citoyen,
                "the real citizen subtype replaces the lightweight reference");
    }

    private static void testInheritedBehaviorForAgent() throws Exception {
        Agent agent = new Agent();
        agent.setId(20);
        agent.setService(new Service());
        FakeUtilisateurDAO users = new FakeUtilisateurDAO(agent);
        FakeNotificationDAO notifications = new FakeNotificationDAO();
        NotificationService service = new NotificationService(notifications, users, () -> Optional.of(agent));

        Notification sms = notificationFor(20, CanalNotification.SMS);
        service.creerNotification(sms);
        check(notifications.insertCalls == 1, "agent uses inherited default channel behavior");
        check(sms.getDestinataire() instanceof Agent, "agent subtype is preserved");
    }

    private static void testNotificationReadsRestoreRealSubtype() throws Exception {
        Citoyen citizen = citizen(30);
        FakeUtilisateurDAO users = new FakeUtilisateurDAO(citizen);
        FakeNotificationDAO notifications = new FakeNotificationDAO();
        Notification stored = notificationFor(30, CanalNotification.APPLICATION);
        stored.setDestinataire(new LightweightUtilisateur(30));
        notifications.byRecipient.add(stored);

        NotificationService service = new NotificationService(notifications, users, () -> Optional.of(citizen));
        List<Notification> result = service.consulterNotifications();
        check(result.size() == 1, "recipient notifications are returned");
        check(result.get(0).getDestinataire() instanceof Citoyen,
                "DAO placeholder is replaced with the actual subtype");
        check(notifications.lastReadRecipient == 30, "recipient is derived from authenticated context");
    }

    private static void testNotificationReadsRequireAuthenticatedContext() throws Exception {
        Citoyen citizen = citizen(40);
        FakeNotificationDAO notifications = new FakeNotificationDAO();
        NotificationService anonymous = new NotificationService(
                notifications, new FakeUtilisateurDAO(citizen), Optional::<Utilisateur>empty);
        expect(SecurityException.class, anonymous::consulterNotifications,
                "anonymous notification read is rejected");
        expect(SecurityException.class, anonymous::consulterNotificationsNonLues,
                "anonymous unread notification read is rejected");
        check(notifications.lastReadRecipient == 0, "DAO is never queried without an authenticated user");
    }

    private static Citoyen citizen(long id) {
        Citoyen citizen = new Citoyen();
        citizen.setId(id);
        return citizen;
    }

    private static Notification notificationFor(long userId, CanalNotification channel) {
        Notification n = new Notification();
        n.setTitre("Test");
        n.setContenu("Notification de test");
        n.setType(TypeNotification.VALIDATION);
        n.setCanal(channel);
        n.setStatutEnvoi(StatutEnvoi.EN_ATTENTE);
        n.setDestinataire(new LightweightUtilisateur(userId));
        return n;
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> expected, ThrowingAction action,
                               String message) throws Exception {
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

    private static final class LightweightUtilisateur extends Utilisateur {
        LightweightUtilisateur(long id) { setId(id); }
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        FakeUtilisateurDAO(Utilisateur user) { this.user = user; }
        public Optional<Utilisateur> findById(long id) {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        public Optional<Utilisateur> findByEmail(String email) { return Optional.empty(); }
        public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        public void updateProfile(Utilisateur user) { throw new UnsupportedOperationException(); }
        public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        public void updateActiveStatus(long id, boolean active) { throw new UnsupportedOperationException(); }
    }

    private static final class FakeNotificationDAO implements NotificationDAO {
        private int insertCalls;
        private long lastReadRecipient;
        private final List<Notification> byRecipient = new ArrayList<>();
        public Optional<Notification> findById(long id) { return Optional.empty(); }
        public List<Notification> findByDestinataireId(long id) {
            lastReadRecipient = id;
            return new ArrayList<>(byRecipient);
        }
        public List<Notification> findUnreadByDestinataireId(long id) {
            lastReadRecipient = id;
            return new ArrayList<>(byRecipient);
        }
        public List<Notification> findPendingToSend(int limit) { return List.of(); }
        public long insert(Notification n) { insertCalls++; n.setId(501); return 501; }
        public void updateDeliveryStatus(long id, StatutEnvoi status, LocalDateTime date) {
            throw new UnsupportedOperationException();
        }
        public void markAsRead(long id, LocalDateTime date) { throw new UnsupportedOperationException(); }
    }
}
