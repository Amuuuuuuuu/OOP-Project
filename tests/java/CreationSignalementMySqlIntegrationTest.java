import dao.interfaces.ZoneGeographiqueDAO;
import dao.interfaces.UtilisateurDAO;
import dao.jdbc.SqlConnectionProvider;
import dao.jdbc.JdbcPieceJointeDAO;
import model.enums.TypeFichier;
import model.enums.TypeProbleme;
import model.geographie.ZoneGeographique;
import model.signalement.ReponseQuestionnaire;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import service.CreationSignalementService;
import service.authentification.BackendAuthentification;
import service.authentification.HacheurMotDePassePbkdf2;
import backend.http.ServeurHttpBackend;
import service.DemandeCreationSignalement;
import service.QuestionnaireService;
import service.ResultatCreationSignalement;
import service.ZoneGeographiqueService;
import service.stockage.DiskStockagePrive;
import service.stockage.FichierEntrant;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Proxy;

/**
 * Intégration réelle du workflow de création contre un schéma MySQL 8.4 isolé.
 * La base civitrack_test est créée depuis le DDL dans le job CI, jamais civitrack.
 */
public final class CreationSignalementMySqlIntegrationTest {
    private static final BigDecimal LATITUDE = new BigDecimal("36.8000000");
    private static final BigDecimal LONGITUDE = new BigDecimal("10.1800000");

    public static void main(String[] args) throws Exception {
        String url = requiredEnv("CIVITRACK_TEST_DB_URL");
        String user = requiredEnv("CIVITRACK_TEST_DB_USER");
        String password = requiredEnv("CIVITRACK_TEST_DB_PASSWORD");
        SqlConnectionProvider connections = () -> DriverManager.getConnection(url, user, password);

        long citizenId;
        long zoneId;
        try (Connection connection = connections.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO utilisateur(nom, prenom, email, mot_de_passe) VALUES(?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration");
                statement.setString(2, "Citizen");
                statement.setString(3, "creation-it-" + UUID.randomUUID() + "@example.test");
                statement.setString(4, "test-only-password-hash");
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Citizen user ID missing.");
                    citizenId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO citoyen(id_utilisateur, rayon_notification) VALUES(?, 5.00)")) {
                statement.setLong(1, citizenId);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO zone_geographique(nom, type_zone) VALUES(?, 'MUNICIPALITE')",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration zone " + UUID.randomUUID());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Zone ID missing.");
                    zoneId = keys.getLong(1);
                }
            }
        }

        Citoyen citizen = new Citoyen();
        citizen.setId(citizenId);
        ZoneGeographique zone = new ZoneGeographique();
        zone.setId(zoneId);
        zone.setNom("Integration zone");
        ZoneGeographiqueDAO zoneDao = (ZoneGeographiqueDAO) Proxy.newProxyInstance(
                CreationSignalementMySqlIntegrationTest.class.getClassLoader(),
                new Class<?>[]{ZoneGeographiqueDAO.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "findContainingPoint", "findById" -> Optional.of(zone);
                    case "findChildren" -> List.of();
                    case "contientPoint" -> true;
                    default -> defaultValue(method.getReturnType());
                });

        Path storageRoot = Files.createTempDirectory("civitrack-creation-it-");
        try {
            DiskStockagePrive storage = new DiskStockagePrive(
                    storageRoot, Duration.ofSeconds(60), 10 * 1024 * 1024, 5);
            CreationSignalementService service = new CreationSignalementService(
                    connections, storage, () -> Optional.of(citizen),
                    new ZoneGeographiqueService(zoneDao), new QuestionnaireService(), message -> { });

            UUID operation = UUID.randomUUID();
            byte[] pdf = "%PDF-1.4\n% CiviTrack integration attachment\n".getBytes(StandardCharsets.US_ASCII);
            DemandeCreationSignalement registeredRequest = new DemandeCreationSignalement(
                    operation, "Nid de poule", "Dégradation de la chaussée devant le bâtiment.",
                    TypeProbleme.NID_DE_POULE, LATITUDE, LONGITUDE, null, null, false, null,
                    answers(), List.of(new FichierEntrant("preuve.pdf", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(pdf))));

            ResultatCreationSignalement created = service.creer(registeredRequest);
            if (created.dejaCree() || created.creeAnonymement()) {
                throw new AssertionError("Registered creation returned an invalid result.");
            }
            String storagePath;
            try (Connection connection = connections.getConnection()) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_signalement, priorite_suggeree, priorite, statut, cree_anonymement "
                                + "FROM signalement WHERE id_operation = ?")) {
                    statement.setString(1, operation.toString());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) throw new AssertionError("Signalement was not committed.");
                        if (rs.getLong("id_signalement") != created.idSignalement()
                                || !"FAIBLE".equals(rs.getString("priorite_suggeree"))
                                || rs.getString("priorite") != null
                                || !"EN_ATTENTE_VALIDATION".equals(rs.getString("statut"))
                                || rs.getBoolean("cree_anonymement")) {
                            throw new AssertionError("Persisted signalement fields do not match the creation contract.");
                        }
                    }
                }
                assertCount(connection, "reponse_questionnaire", created.idSignalement(), 6);
                assertCount(connection, "historique_statut", created.idSignalement(), 1);
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT chemin_fichier, id_tentative_stockage FROM piece_jointe WHERE id_signalement = ?")) {
                    statement.setLong(1, created.idSignalement());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) throw new AssertionError("Attachment metadata was not committed.");
                        storagePath = rs.getString("chemin_fichier");
                        String tentativeValue = rs.getString("id_tentative_stockage");
                        if (tentativeValue == null) {
                            throw new AssertionError("Attachment metadata is missing its storage attempt ID.");
                        }
                        UUID storageAttempt = UUID.fromString(tentativeValue);
                        JdbcPieceJointeDAO attachmentDao = new JdbcPieceJointeDAO(connection);
                        if (!attachmentDao.findStoragePathsByTentativeId(storageAttempt).contains(storagePath)) {
                            throw new AssertionError("Exact storage-attempt lookup did not find the attachment.");
                        }
                        if (!attachmentDao.findStoragePathsReferencedOutsideTentative(
                                storageAttempt, List.of(storagePath)).isEmpty()) {
                            throw new AssertionError("Attachment was incorrectly reported as an external reference.");
                        }
                        if (rs.next()) throw new AssertionError("Unexpected attachment count.");
                    }
                }
            }
            try (InputStream stored = storage.ouvrirFichierFinal(storagePath)) {
                if (!java.util.Arrays.equals(pdf, stored.readAllBytes())) {
                    throw new AssertionError("Promoted attachment content differs from the upload.");
                }
            }

            DemandeCreationSignalement replayRequest = new DemandeCreationSignalement(
                    operation, null, null, null, null, null, null, null, false, null,
                    List.of(), List.of());
            ResultatCreationSignalement replay = service.creer(replayRequest);
            if (!replay.dejaCree() || replay.idSignalement() != created.idSignalement()) {
                throw new AssertionError("Idempotent replay did not return the stored signalement.");
            }

            // Deux requêtes simultanées avec le même idOperation doivent créer
            // une seule ligne et retourner le même résultat aux deux appelants.
            UUID concurrentOperation = UUID.randomUUID();
            CountDownLatch startTogether = new CountDownLatch(1);
            ExecutorService executor = Executors.newFixedThreadPool(2);
            try {
                Future<ResultatCreationSignalement> first = executor.submit(() -> {
                    startTogether.await();
                    return service.creer(registeredRequest(concurrentOperation));
                });
                Future<ResultatCreationSignalement> second = executor.submit(() -> {
                    startTogether.await();
                    return service.creer(registeredRequest(concurrentOperation));
                });
                startTogether.countDown();
                ResultatCreationSignalement firstResult = first.get();
                ResultatCreationSignalement secondResult = second.get();
                if (firstResult.idSignalement() != secondResult.idSignalement()
                        || firstResult.dejaCree() == secondResult.dejaCree()) {
                    throw new AssertionError("Concurrent idempotency did not converge on one creation result.");
                }
                try (Connection connection = connections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT COUNT(*) FROM signalement WHERE id_operation = ?")) {
                    statement.setString(1, concurrentOperation.toString());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != 1) {
                            throw new AssertionError("Concurrent replay inserted more than one signalement.");
                        }
                    }
                }
            } finally {
                executor.shutdownNow();
            }

            UUID anonymousOperation = UUID.randomUUID();
            String trackingCode = "ABCDEFGHJKLMNPQRSTUV";
            ResultatCreationSignalement anonymous = new CreationSignalementService(
                    connections, storage, () -> Optional.empty(),
                    new ZoneGeographiqueService(zoneDao), new QuestionnaireService(), message -> { })
                    .creer(new DemandeCreationSignalement(
                            anonymousOperation, "Trottoir endommagé", "Un trottoir est impraticable.",
                            TypeProbleme.TROTTOIR_ENDOMMAGE, LATITUDE, LONGITUDE, null, null,
                            true, trackingCode, answers(), List.of()));
            if (!anonymous.creeAnonymement() || anonymous.dejaCree()) {
                throw new AssertionError("Anonymous creation returned an invalid result.");
            }
            String expectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(trackingCode.getBytes(StandardCharsets.US_ASCII)));
            try (Connection connection = connections.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT id_citoyen_lie, cree_anonymement, code_suivi_hash "
                                 + "FROM signalement WHERE id_signalement = ?")) {
                statement.setLong(1, anonymous.idSignalement());
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next() || rs.getObject("id_citoyen_lie") != null
                            || !rs.getBoolean("cree_anonymement")
                            || !expectedHash.equals(rs.getString("code_suivi_hash"))) {
                        throw new AssertionError("Anonymous tracking secret was not stored as a SHA-256 hash only.");
                    }
                }
            }

            // Le même workflow est ensuite vérifié via le vrai serveur HTTP et une session.
            String loginPassword = "integration-http-password";
            String loginEmail = "creation-http-" + UUID.randomUUID() + "@example.test";
            citizen.setEmail(loginEmail);
            citizen.setMotDePasseHash(
                    new HacheurMotDePassePbkdf2().hacher(loginPassword.toCharArray()));
            BackendAuthentification httpAuth = new BackendAuthentification(
                    new IntegrationUtilisateurDAO(citizen));
            String bearer = httpAuth.serviceAuthentification()
                    .connecter(loginEmail, loginPassword.toCharArray())
                    .orElseThrow(() -> new AssertionError("HTTP integration login failed."))
                    .getJeton();

            CreationSignalementService httpCreationService = new CreationSignalementService(
                    connections, storage, httpAuth.contexteAuthentification(),
                    new ZoneGeographiqueService(zoneDao), new QuestionnaireService(), message -> { });
            try (ServeurHttpBackend server = new ServeurHttpBackend(
                    httpAuth, null, null, httpCreationService, new QuestionnaireService(),
                    new InetSocketAddress("127.0.0.1", 0))) {
                server.demarrer();
                HttpClient client = HttpClient.newHttpClient();
                ObjectMapper mapper = new ObjectMapper();
                String endpoint = "http://127.0.0.1:" + server.getPort()
                        + "/api/signalements/creation";

                UUID httpOperation = UUID.randomUUID();
                HttpResponse<String> httpCreated = client.send(
                        HttpRequest.newBuilder(URI.create(endpoint))
                                .header("Authorization", "Bearer " + bearer)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        creationJson(httpOperation, "Création HTTP", false, null)))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (httpCreated.statusCode() != 201) {
                    throw new AssertionError("HTTP creation failed: " + httpCreated.statusCode()
                            + " " + httpCreated.body());
                }
                JsonNode httpResult = mapper.readTree(httpCreated.body());
                long httpSignalementId = httpResult.get("idSignalement").asLong();
                if (!httpResult.get("reference").asText().startsWith("CT-")
                        || httpResult.get("dejaCree").asBoolean()
                        || httpResult.get("creeAnonymement").asBoolean()
                        || httpCreated.body().contains("codeSuivi")) {
                    throw new AssertionError("HTTP creation response exposed invalid or sensitive fields.");
                }

                try (Connection connection = connections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT id_citoyen_lie, cree_anonymement FROM signalement WHERE id_signalement = ?")) {
                    statement.setLong(1, httpSignalementId);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next() || rs.getLong("id_citoyen_lie") != citizenId
                                || rs.getBoolean("cree_anonymement")) {
                            throw new AssertionError("HTTP creation did not derive the persisted Citizen from the session.");
                        }
                    }
                }

                HttpResponse<String> httpReplay = client.send(
                        HttpRequest.newBuilder(URI.create(endpoint))
                                .header("Authorization", "Bearer " + bearer)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        "{\\"idOperation\\":\\"" + httpOperation + "\\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (httpReplay.statusCode() != 200
                        || !mapper.readTree(httpReplay.body()).get("dejaCree").asBoolean()
                        || mapper.readTree(httpReplay.body()).get("idSignalement").asLong() != httpSignalementId) {
                    throw new AssertionError("HTTP idempotent replay did not return the original signalement.");
                }

                UUID httpAnonymousOperation = UUID.randomUUID();
                String httpTrackingCode = "BCDEFGHJKLMNPQRSTVW2";
                HttpResponse<String> httpAnonymous = client.send(
                        HttpRequest.newBuilder(URI.create(endpoint))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        creationJson(httpAnonymousOperation, "Création anonyme HTTP",
                                                true, httpTrackingCode)))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (httpAnonymous.statusCode() != 201
                        || !mapper.readTree(httpAnonymous.body()).get("creeAnonymement").asBoolean()) {
                    throw new AssertionError("Anonymous HTTP creation failed: "
                            + httpAnonymous.statusCode() + " " + httpAnonymous.body());
                }
                long anonymousHttpId = mapper.readTree(httpAnonymous.body()).get("idSignalement").asLong();
                String httpExpectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(httpTrackingCode.getBytes(StandardCharsets.US_ASCII)));
                try (Connection connection = connections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT id_citoyen_lie, cree_anonymement, code_suivi_hash "
                                     + "FROM signalement WHERE id_signalement = ?")) {
                    statement.setLong(1, anonymousHttpId);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next() || rs.getObject("id_citoyen_lie") != null
                                || !rs.getBoolean("cree_anonymement")
                                || !httpExpectedHash.equals(rs.getString("code_suivi_hash"))) {
                            throw new AssertionError("Anonymous HTTP tracking code was not persisted as a hash.");
                        }
                    }
                }
            }

            System.out.println("CreationSignalementMySqlIntegrationTest: OK");
        } finally {
            try (var paths = Files.walk(storageRoot)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                });
            }
        }
    }

    private static String creationJson(UUID operation, String title,
                                       boolean anonymous, String trackingCode) {
        String codeJson = trackingCode == null ? "null" : "\\"" + trackingCode + "\\"";
        return """
                {
                  "idOperation": "%s",
                  "titre": "%s",
                  "description": "Dégradation de la chaussée constatée sur place.",
                  "typeProbleme": "NID_DE_POULE",
                  "latitude": 36.8000000,
                  "longitude": 10.1800000,
                  "creeAnonymement": %s,
                  "codeSuivi": %s,
                  "reponsesQuestionnaire": [
                    {"codeQuestion":"Q01","valeurReponse":"LIMITE","versionDefinition":"1.0.0"},
                    {"codeQuestion":"Q02","valeurReponse":"MOINS_24H","versionDefinition":"1.0.0"},
                    {"codeQuestion":"Q03","valeurReponse":"POINT_LOCALISE","versionDefinition":"1.0.0"},
                    {"codeQuestion":"Q04","valeurReponse":"AUCUN_DANGER","versionDefinition":"1.0.0"},
                    {"codeQuestion":"Q05","valeurReponse":"DE_UN_A_CINQ","versionDefinition":"1.0.0"},
                    {"codeQuestion":"Q06","valeurReponse":"STABLE_OU_AMELIORE","versionDefinition":"1.0.0"}
                  ]
                }
                """.formatted(operation, title, anonymous, codeJson);
    }

    private static final class IntegrationUtilisateurDAO implements UtilisateurDAO {
        private final Citoyen citizen;
        private IntegrationUtilisateurDAO(Citoyen citizen) { this.citizen = citizen; }
        @Override public Optional<model.utilisateur.Utilisateur> findById(long id) {
            return citizen.getId() == id ? Optional.of(citizen) : Optional.empty();
        }
        @Override public Optional<model.utilisateur.Utilisateur> findByEmail(String email) {
            return citizen.getEmail().equalsIgnoreCase(email) ? Optional.of(citizen) : Optional.empty();
        }
        @Override public long insertCitoyen(Citoyen value) { throw new UnsupportedOperationException(); }
        @Override public long createEmploye(Employe value) { throw new UnsupportedOperationException(); }
        @Override public void updateProfile(model.utilisateur.Utilisateur value) { throw new UnsupportedOperationException(); }
        @Override public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        @Override public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }

    private static DemandeCreationSignalement registeredRequest(UUID operation) {
        return new DemandeCreationSignalement(
                operation, "Signalement concurrent", "Création concurrente de test.",
                TypeProbleme.FISSURE_CHAUSSEE, LATITUDE, LONGITUDE, null, null,
                false, null, answers(), List.of());
    }

    private static List<ReponseQuestionnaire> answers() {
        return List.of(answer("Q01", "LIMITE"), answer("Q02", "MOINS_24H"),
                answer("Q03", "POINT_LOCALISE"), answer("Q04", "AUCUN_DANGER"),
                answer("Q05", "DE_UN_A_CINQ"), answer("Q06", "STABLE_OU_AMELIORE"));
    }

    private static ReponseQuestionnaire answer(String question, String value) {
        ReponseQuestionnaire answer = new ReponseQuestionnaire();
        answer.setCodeQuestion(question);
        answer.setValeurReponse(value);
        answer.setVersionDefinition("1.0.0");
        return answer;
    }

    private static void assertCount(Connection connection, String table, long signalementId, int expected)
            throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM " + table + " WHERE id_signalement = ?")) {
            statement.setLong(1, signalementId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next() || rs.getInt(1) != expected) {
                    throw new AssertionError("Unexpected row count in " + table + ".");
                }
            }
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        if (type == char.class) return '\0';
        return null;
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing environment variable: " + name);
        return value;
    }
}
