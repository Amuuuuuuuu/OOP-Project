package backend.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dao.interfaces.UtilisateurDAO;
import dao.interfaces.NotificationDAO;
import dao.jdbc.JdbcZoneGeographiqueDAO;
import model.enums.CanalNotification;
import model.enums.StatutEnvoi;
import model.enums.TypeNotification;
import model.notification.Notification;
import service.NotificationService;
import service.CreationSignalementService;
import service.QuestionnaireService;
import service.ZoneGeographiqueService;
import service.stockage.DiskStockagePrive;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.authentification.BackendAuthentification;
import service.authentification.HacheurMotDePassePbkdf2;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.time.Duration;
import java.util.UUID;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.util.Optional;

/** Tests HTTP de login/logout, erreurs génériques et limites de requête. */
public final class ServeurHttpBackendTest {
    public static void main(String[] args) throws Exception {
        Citoyen citizen = new Citoyen();
        citizen.setId(301);
        citizen.setEmail("http@example.test");
        citizen.setMotDePasseHash(
                new HacheurMotDePassePbkdf2().hacher("correct-password".toCharArray()));
        BackendAuthentification backend = new BackendAuthentification(new FakeUtilisateurDAO(citizen));

        boolean remoteBindingRejected = false;
        try {
            new ServeurHttpBackend(backend, new InetSocketAddress("0.0.0.0", 0));
        } catch (IllegalArgumentException expected) {
            remoteBindingRejected = true;
        }
        assert remoteBindingRejected : "Plain HTTP must not bind to a network interface.";

        try (ServeurHttpBackend server = new ServeurHttpBackend(
                backend, new InetSocketAddress("127.0.0.1", 0))) {
            server.demarrer();
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.getPort();
            ObjectMapper mapper = new ObjectMapper();

            HttpResponse<String> login = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"email\":\"http@example.test\",\"motDePasse\":\"correct-password\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert login.statusCode() == 200 : login.body();
            JsonNode loginJson = mapper.readTree(login.body());
            String token = loginJson.get("jeton").asText();
            assert !token.isBlank();
            assert loginJson.hasNonNull("creeLe");
            assert loginJson.hasNonNull("expireLe");

            HttpResponse<String> wrongPassword = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"email\":\"http@example.test\",\"motDePasse\":\"wrong-password\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongPassword.statusCode() == 401;
            assert mapper.readTree(wrongPassword.body()).get("message").asText()
                    .equals("Identifiants invalides.");

            HttpResponse<String> wrongContentType = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "text/plain")
                            .POST(HttpRequest.BodyPublishers.ofString("{}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongContentType.statusCode() == 415;

            HttpResponse<String> wrongMethod = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongMethod.statusCode() == 405;

            HttpResponse<String> oversized = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("x".repeat(9000)))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert oversized.statusCode() == 413;

            HttpResponse<String> logout = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/logout"))
                            .header("Authorization", "Bearer " + token)
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert logout.statusCode() == 204;

            boolean revoked = false;
            try {
                backend.requetesAuthentifiees().executer(token, () -> true);
            } catch (SecurityException expected) {
                revoked = true;
            }
            assert revoked : "Logout must revoke the server-side session.";
        }

        // Les routes métier dérivent le destinataire de la session, jamais d'un query parameter.
        Notification notification = new Notification();
        notification.setId(77);
        notification.setTitre("Signalement reçu");
        notification.setContenu("Votre signalement est enregistré.");
        notification.setType(TypeNotification.VALIDATION);
        notification.setCanal(CanalNotification.APPLICATION);
        notification.setStatutEnvoi(StatutEnvoi.ENVOYEE);
        Utilisateur destinatairePlaceholder = new Citoyen();
        destinatairePlaceholder.setId(301);
        notification.setDestinataire(destinatairePlaceholder);
        NotificationService notificationService = new NotificationService(
                new FakeNotificationDAO(notification), new FakeUtilisateurDAO(citizen), backend.contexteAuthentification());

        try (ServeurHttpBackend server = new ServeurHttpBackend(
                backend, null, notificationService, new InetSocketAddress("127.0.0.1", 0))) {
            server.demarrer();
            ObjectMapper mapper = new ObjectMapper();
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.getPort();
            String token = backend.serviceAuthentification()
                    .connecter("http@example.test", "correct-password".toCharArray())
                    .orElseThrow().getJeton();

            HttpResponse<String> anonymous = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/notifications")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assert anonymous.statusCode() == 401;

            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/notifications?userId=999"))
                            .header("Authorization", "Bearer " + token)
                            .GET().build(), HttpResponse.BodyHandlers.ofString());
            assert response.statusCode() == 200 : response.body();
            JsonNode items = mapper.readTree(response.body());
            assert items.isArray() && items.size() == 1;
            assert items.get(0).get("id").asLong() == 77;
            assert !response.body().contains("destinataire");
            assert !response.body().contains("motDePasseHash");
        }

        // La création publique et la définition active du questionnaire sont exposées.
        var creationRoot = Files.createTempDirectory("civitrack-http-creation-");
        try {
            CreationSignalementService creationService = new CreationSignalementService(
                    () -> { throw new SQLException("Connexion volontairement indisponible dans ce test."); },
                    new DiskStockagePrive(creationRoot, Duration.ofMinutes(10), 10L * 1024 * 1024, 5),
                    backend.contexteAuthentification(),
                    new ZoneGeographiqueService(new JdbcZoneGeographiqueDAO()),
                    new QuestionnaireService(),
                    ignored -> { });
            try (ServeurHttpBackend server = new ServeurHttpBackend(
                    backend, null, null, creationService, new QuestionnaireService(),
                    new InetSocketAddress("127.0.0.1", 0))) {
                server.demarrer();
                HttpClient client = HttpClient.newHttpClient();
                String base = "http://127.0.0.1:" + server.getPort();

                HttpResponse<String> definition = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/questionnaire/definition-active"))
                                .GET().build(), HttpResponse.BodyHandlers.ofString());
                assert definition.statusCode() == 200 : definition.body();
                JsonNode definitionJson = new ObjectMapper().readTree(definition.body());
                assert definitionJson.hasNonNull("version");
                assert definitionJson.get("questions").isArray();
                assert !definition.body().contains("prioriteCritique");
                assert !definition.body().contains("score");

                HttpResponse<String> wrongMethod = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .GET().build(), HttpResponse.BodyHandlers.ofString());
                assert wrongMethod.statusCode() == 405;

                HttpResponse<String> wrongContentType = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .header("Content-Type", "text/plain")
                                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assert wrongContentType.statusCode() == 415;

                HttpResponse<String> invalidJson = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assert invalidJson.statusCode() == 400;

                HttpResponse<String> invalidToken = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .header("Authorization", "Bearer invalid-token")
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        "{\\"idOperation\\":\\"" + UUID.randomUUID()
                                                + "\\",\\"creeAnonymement\\":true}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assert invalidToken.statusCode() == 401;

                String anonymousRequest = "{\"idOperation\":\""
                        + UUID.randomUUID() + "\",\"creeAnonymement\":true}";
                HttpResponse<String> anonymous = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(anonymousRequest))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assert anonymous.statusCode() == 503
                        : "Anonymous requests must reach the creation service without requiring login.";

                HttpResponse<String> oversized = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/signalements/creation"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("x".repeat(17 * 1024)))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assert oversized.statusCode() == 413;
            }
        } finally {
            try (var paths = Files.walk(creationRoot)) {
                for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }

        System.out.println("ServeurHttpBackendTest: OK");
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        private FakeUtilisateurDAO(Utilisateur user) { this.user = user; }

        @Override public Optional<Utilisateur> findById(long id) throws SQLException {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        @Override public Optional<Utilisateur> findByEmail(String email) throws SQLException {
            return email.equalsIgnoreCase(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        @Override public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        @Override public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        @Override public void updateProfile(Utilisateur utilisateur) { throw new UnsupportedOperationException(); }
        @Override public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        @Override public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }
    private static final class FakeNotificationDAO implements NotificationDAO {
        private final Notification notification;
        private FakeNotificationDAO(Notification notification) { this.notification = notification; }
        @Override public Optional<Notification> findById(long id) { return Optional.empty(); }
        @Override public java.util.List<Notification> findByDestinataireId(long id) {
            return id == 301 ? java.util.List.of(notification) : java.util.List.of();
        }
        @Override public java.util.List<Notification> findUnreadByDestinataireId(long id) {
            return id == 301 ? java.util.List.of(notification) : java.util.List.of();
        }
        @Override public java.util.List<Notification> findPendingToSend(int limit) { return java.util.List.of(); }
        @Override public long insert(Notification value) { throw new UnsupportedOperationException(); }
        @Override public void updateDeliveryStatus(long id, StatutEnvoi statut, java.time.LocalDateTime date) { throw new UnsupportedOperationException(); }
        @Override public void markAsRead(long id, java.time.LocalDateTime date) { throw new UnsupportedOperationException(); }
    }

}
