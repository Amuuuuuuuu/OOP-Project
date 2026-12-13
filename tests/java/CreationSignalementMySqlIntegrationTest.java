import dao.interfaces.ZoneGeographiqueDAO;
import dao.jdbc.SqlConnectionProvider;
import dao.jdbc.JdbcUtilisateurDAO;
import backend.http.ServeurHttpBackend;
import service.authentification.BackendAuthentification;
import service.authentification.HacheurMotDePassePbkdf2;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import dao.jdbc.JdbcPieceJointeDAO;
import model.enums.TypeFichier;
import model.enums.CategoriePieceJointe;
import model.enums.TypeProbleme;
import model.geographie.ZoneGeographique;
import model.signalement.ReponseQuestionnaire;
import model.utilisateur.Citoyen;
import service.CreationSignalementService;
import service.PieceJointeService;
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
        String citizenEmail = "creation-it-" + UUID.randomUUID() + "@example.test";
        String citizenPassword = "integration-password";
        String citizenPasswordHash = new HacheurMotDePassePbkdf2().hacher(citizenPassword.toCharArray());
        String secondCitizenEmail = "creation-it-other-" + UUID.randomUUID() + "@example.test";
        String secondCitizenPassword = "other-integration-password";
        String secondCitizenPasswordHash = new HacheurMotDePassePbkdf2().hacher(secondCitizenPassword.toCharArray());
        String adminEmail = "creation-it-admin-" + UUID.randomUUID() + "@example.test";
        String adminPassword = "admin-integration-password";
        String adminPasswordHash = new HacheurMotDePassePbkdf2().hacher(adminPassword.toCharArray());
        String agentEmail = "creation-it-agent-" + UUID.randomUUID() + "@example.test";
        String agentPassword = "agent-integration-password";
        String agentPasswordHash = new HacheurMotDePassePbkdf2().hacher(agentPassword.toCharArray());
        long secondCitizenId;
        long adminId;
        long agentId;
        try (Connection connection = connections.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO utilisateur(nom, prenom, email, mot_de_passe) VALUES(?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration");
                statement.setString(2, "Citizen");
                statement.setString(3, citizenEmail);
                statement.setString(4, citizenPasswordHash);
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
                    "INSERT INTO utilisateur(nom, prenom, email, mot_de_passe) VALUES(?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration");
                statement.setString(2, "Other Citizen");
                statement.setString(3, secondCitizenEmail);
                statement.setString(4, secondCitizenPasswordHash);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Second citizen user ID missing.");
                    secondCitizenId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO citoyen(id_utilisateur, rayon_notification) VALUES(?, 5.00)")) {
                statement.setLong(1, secondCitizenId);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO utilisateur(nom, prenom, email, mot_de_passe) VALUES(?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration");
                statement.setString(2, "Administrator");
                statement.setString(3, adminEmail);
                statement.setString(4, adminPasswordHash);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Administrator user ID missing.");
                    adminId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO employe(id_utilisateur, matricule, fonction, date_recrutement, id_service, type_employe) "
                            + "VALUES(?, ?, 'Administrateur', CURRENT_DATE, NULL, 'ADMINISTRATEUR')")) {
                statement.setLong(1, adminId);
                statement.setString(2, "ADM-" + UUID.randomUUID());
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO administrateur(id_employe) VALUES(?)")) {
                statement.setLong(1, adminId);
                statement.executeUpdate();
            }

            long serviceId;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO service(nom) VALUES(?)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration service " + UUID.randomUUID());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Service ID missing.");
                    serviceId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO utilisateur(nom, prenom, email, mot_de_passe) VALUES(?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "Integration");
                statement.setString(2, "Agent");
                statement.setString(3, agentEmail);
                statement.setString(4, agentPasswordHash);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new AssertionError("Agent user ID missing.");
                    agentId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO employe(id_utilisateur, matricule, fonction, date_recrutement, id_service, type_employe) "
                            + "VALUES(?, ?, 'Agent', CURRENT_DATE, ?, 'AGENT')")) {
                statement.setLong(1, agentId);
                statement.setString(2, "AGT-" + UUID.randomUUID());
                statement.setLong(3, serviceId);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO agent(id_employe) VALUES(?)")) {
                statement.setLong(1, agentId);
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

            // Intégration réelle du cycle de vie d'une pièce jointe sur un signalement existant.
            PieceJointeService attachmentService = new PieceJointeService(storage, () -> Optional.of(citizen));
            long attachmentId = attachmentService.ajouter(
                    created.idSignalement(), null, CategoriePieceJointe.AVANT_INTERVENTION,
                    "  Photo initiale  ",
                    new FichierEntrant("preuve-api.pdf", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(pdf)));

            var listedAttachments = attachmentService.consulterParSignalement(created.idSignalement());
            if (listedAttachments.size() != 2) {
                throw new AssertionError("Attachment listing did not return both persisted attachments.");
            }
            var uploaded = listedAttachments.stream()
                    .filter(piece -> piece.getId() == attachmentId).findFirst()
                    .orElseThrow(() -> new AssertionError("Uploaded attachment is missing from listing."));
            if (!"Photo initiale".equals(uploaded.getDescription())
                    || !"preuve-api.pdf".equals(uploaded.getNomFichier())
                    || uploaded.getCheminFichier() == null || uploaded.getCheminFichier().isBlank()) {
                throw new AssertionError("Attachment metadata was not persisted as expected.");
            }
            String uploadedStoragePath = uploaded.getCheminFichier();

            var download = attachmentService.telecharger(attachmentId);
            try (InputStream downloadedContent = download.contenu()) {
                if (!"preuve-api.pdf".equals(download.nomOriginal())
                        || download.type() != TypeFichier.DOCUMENT
                        || !java.util.Arrays.equals(pdf, downloadedContent.readAllBytes())) {
                    throw new AssertionError("Attachment download differs from the uploaded content.");
                }
            }

            attachmentService.modifierDescription(attachmentId, "Description corrigée");
            var updated = attachmentService.consulterParSignalement(created.idSignalement()).stream()
                    .filter(piece -> piece.getId() == attachmentId).findFirst()
                    .orElseThrow(() -> new AssertionError("Updated attachment disappeared."));
            if (!"Description corrigée".equals(updated.getDescription())) {
                throw new AssertionError("Attachment description was not updated.");
            }

            // Un autre citoyen ne peut ni consulter le dossier ni modifier la pièce.
            Citoyen otherCitizen = new Citoyen();
            otherCitizen.setId(citizenId + 1000000);
            PieceJointeService otherCitizenService = new PieceJointeService(storage, () -> Optional.of(otherCitizen));
            boolean foreignListingDenied = false;
            try {
                otherCitizenService.consulterParSignalement(created.idSignalement());
            } catch (SecurityException expected) {
                foreignListingDenied = true;
            }
            if (!foreignListingDenied) {
                throw new AssertionError("A different citizen was allowed to list private attachments.");
            }
            boolean foreignUpdateDenied = false;
            try {
                otherCitizenService.modifierDescription(attachmentId, "Modification interdite");
            } catch (SecurityException expected) {
                foreignUpdateDenied = true;
            }
            if (!foreignUpdateDenied) {
                throw new AssertionError("A different citizen was allowed to modify the attachment.");
            }

            if (!attachmentService.supprimer(attachmentId)) {
                throw new AssertionError("Attachment deletion did not report success.");
            }
            try (Connection connection = connections.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT COUNT(*) FROM piece_jointe WHERE id_piece_jointe = ?")) {
                statement.setLong(1, attachmentId);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) != 0) {
                        throw new AssertionError("Attachment metadata remained after deletion.");
                    }
                }
            }
            if (Files.exists(storageRoot.resolve(uploadedStoragePath))) {
                throw new AssertionError("Private attachment file remained after deletion.");
            }

            // Deuxième signalement pour tester indépendamment le rejet.
            ResultatCreationSignalement rejectedTarget = service.creer(new DemandeCreationSignalement(
                    UUID.randomUUID(), "Trottoir dégradé", "Deuxième dossier pour le test de rejet.",
                    TypeProbleme.TROTTOIR_ENDOMMAGE, LATITUDE, LONGITUDE, null, null, false, null,
                    answers(), List.of()));
            if (rejectedTarget.dejaCree()) {
                throw new AssertionError("Second decision-test signalement was unexpectedly replayed.");
            }

            // Vérification des vraies routes de décision avec des comptes MySQL de chaque rôle.
            BackendAuthentification httpAuth = new BackendAuthentification(new JdbcUtilisateurDAO());
            String httpToken = httpAuth.serviceAuthentification()
                    .connecter(citizenEmail, citizenPassword.toCharArray())
                    .orElseThrow(() -> new AssertionError("Database-backed login failed."))
                    .getJeton();
            String adminToken = httpAuth.serviceAuthentification()
                    .connecter(adminEmail, adminPassword.toCharArray())
                    .orElseThrow(() -> new AssertionError("Database-backed administrator login failed."))
                    .getJeton();
            String agentToken = httpAuth.serviceAuthentification()
                    .connecter(agentEmail, agentPassword.toCharArray())
                    .orElseThrow(() -> new AssertionError("Database-backed agent login failed."))
                    .getJeton();
            String citizenDecisionToken = httpToken;
            String decisionBase;
            try (ServeurHttpBackend decisionServer = new ServeurHttpBackend(
                    httpAuth, new service.SignalementService(httpAuth.contexteAuthentification()),
                    null, new InetSocketAddress("127.0.0.1", 0))) {
                decisionServer.demarrer();
                HttpClient decisionClient = HttpClient.newHttpClient();
                decisionBase = "http://127.0.0.1:" + decisionServer.getPort();

                HttpResponse<String> anonymousDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + created.idSignalement() + "/valider"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{\"commentaire\":\"Anonyme\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (anonymousDecision.statusCode() != 401) {
                    throw new AssertionError("Anonymous decision must return 401.");
                }

                HttpResponse<String> invalidSessionDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + created.idSignalement() + "/valider"))
                                .header("Authorization", "Bearer invalid-token")
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (invalidSessionDecision.statusCode() != 401) {
                    throw new AssertionError("Invalid session decision must return 401.");
                }

                HttpResponse<String> citizenDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + created.idSignalement() + "/valider"))
                                .header("Authorization", "Bearer " + citizenDecisionToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{\"commentaire\":\"Citoyen interdit\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (citizenDecision.statusCode() != 403) {
                    throw new AssertionError("Citizen decision must return 403, got " + citizenDecision.statusCode());
                }

                HttpResponse<String> agentDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + rejectedTarget.idSignalement() + "/rejeter"))
                                .header("Authorization", "Bearer " + agentToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{\"commentaire\":\"Agent interdit\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (agentDecision.statusCode() != 403) {
                    throw new AssertionError("Agent decision must return 403, got " + agentDecision.statusCode());
                }

                HttpResponse<String> adminValidation = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + created.idSignalement() + "/valider"))
                                .header("Authorization", "Bearer " + adminToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        "{\"commentaire\":\"  Validation administrative  \"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (adminValidation.statusCode() != 204) {
                    throw new AssertionError("Administrator validation failed: " + adminValidation.statusCode());
                }

                HttpResponse<String> adminRejection = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + rejectedTarget.idSignalement() + "/rejeter"))
                                .header("Authorization", "Bearer " + adminToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        "{\"commentaire\":\"Rejet justifié\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (adminRejection.statusCode() != 204) {
                    throw new AssertionError("Administrator rejection failed: " + adminRejection.statusCode());
                }

                HttpResponse<String> duplicateDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + created.idSignalement() + "/valider"))
                                .header("Authorization", "Bearer " + adminToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (duplicateDecision.statusCode() != 409) {
                    throw new AssertionError("A repeated decision must return 409, got " + duplicateDecision.statusCode());
                }

                try (Connection connection = connections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE utilisateur SET actif = FALSE WHERE id_utilisateur = ?")) {
                    statement.setLong(1, adminId);
                    if (statement.executeUpdate() != 1) {
                        throw new AssertionError("Administrator account could not be disabled.");
                    }
                }
                HttpResponse<String> disabledAdminDecision = decisionClient.send(
                        HttpRequest.newBuilder(URI.create(decisionBase + "/api/signalements/"
                                        + rejectedTarget.idSignalement() + "/rejeter"))
                                .header("Authorization", "Bearer " + adminToken)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                        "{\"commentaire\":\"Compte désactivé\"}"))
                                .build(), HttpResponse.BodyHandlers.ofString());
                if (disabledAdminDecision.statusCode() != 401) {
                    throw new AssertionError("Disabled administrator session must return 401, got "
                            + disabledAdminDecision.statusCode());
                }
            }

            try (Connection connection = connections.getConnection()) {
                assertDecision(connection, created.idSignalement(), "VALIDE", adminId,
                        "Validation administrative", 2);
                assertDecision(connection, rejectedTarget.idSignalement(), "REJETE", adminId,
                        "Rejet justifié", 2);
            }

            PieceJointeService httpAttachmentService = new PieceJointeService(storage, httpAuth.contexteAuthentification());
            try (ServeurHttpBackend httpServer = new ServeurHttpBackend(
                    httpAuth, null, null, httpAttachmentService, new InetSocketAddress("127.0.0.1", 0))) {
                httpServer.demarrer();
                HttpClient http = HttpClient.newHttpClient();
                ObjectMapper mapper = new ObjectMapper();
                String base = "http://127.0.0.1:" + httpServer.getPort();
                String signalementPath = base + "/api/signalements/" + created.idSignalement() + "/pieces-jointes";

                HttpResponse<String> httpUpload = http.send(
                        HttpRequest.newBuilder(URI.create(signalementPath))
                                .header("Authorization", "Bearer " + httpToken)
                                .header("Content-Type", "application/octet-stream")
                                .header("X-File-Name", "preuve-http.pdf")
                                .header("X-File-Type", "DOCUMENT")
                                .header("X-Attachment-Category", "AVANT_INTERVENTION")
                                .header("X-Description", "Upload HTTP")
                                .POST(HttpRequest.BodyPublishers.ofByteArray(pdf)).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (httpUpload.statusCode() != 201) {
                    throw new AssertionError("HTTP upload failed: " + httpUpload.statusCode() + " " + httpUpload.body());
                }
                long httpAttachmentId = mapper.readTree(httpUpload.body()).get("id").asLong();

                String secondHttpToken = httpAuth.serviceAuthentification()
                        .connecter(secondCitizenEmail, secondCitizenPassword.toCharArray())
                        .orElseThrow(() -> new AssertionError("Second database-backed login failed."))
                        .getJeton();
                String attachmentPath = base + "/api/pieces-jointes/" + httpAttachmentId;
                String downloadPath = attachmentPath + "/download";

                HttpResponse<String> foreignList = http.send(
                        HttpRequest.newBuilder(URI.create(signalementPath))
                                .header("Authorization", "Bearer " + secondHttpToken).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (foreignList.statusCode() != 403) {
                    throw new AssertionError("Foreign citizen listing must return 403, got " + foreignList.statusCode());
                }

                HttpResponse<byte[]> foreignDownload = http.send(
                        HttpRequest.newBuilder(URI.create(downloadPath))
                                .header("Authorization", "Bearer " + secondHttpToken).GET().build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                if (foreignDownload.statusCode() != 403) {
                    throw new AssertionError("Foreign citizen download must return 403, got " + foreignDownload.statusCode());
                }

                HttpResponse<Void> foreignUpdate = http.send(
                        HttpRequest.newBuilder(URI.create(attachmentPath))
                                .header("Authorization", "Bearer " + secondHttpToken)
                                .header("Content-Type", "application/json")
                                .method("PATCH", HttpRequest.BodyPublishers.ofString(
                                        "{\"description\":\"Intrusion\"}")).build(),
                        HttpResponse.BodyHandlers.discarding());
                if (foreignUpdate.statusCode() != 403) {
                    throw new AssertionError("Foreign citizen update must return 403, got " + foreignUpdate.statusCode());
                }

                HttpResponse<Void> foreignDelete = http.send(
                        HttpRequest.newBuilder(URI.create(attachmentPath))
                                .header("Authorization", "Bearer " + secondHttpToken).DELETE().build(),
                        HttpResponse.BodyHandlers.discarding());
                if (foreignDelete.statusCode() != 403) {
                    throw new AssertionError("Foreign citizen deletion must return 403, got " + foreignDelete.statusCode());
                }

                HttpResponse<String> foreignUpload = http.send(
                        HttpRequest.newBuilder(URI.create(signalementPath))
                                .header("Authorization", "Bearer " + secondHttpToken)
                                .header("Content-Type", "application/octet-stream")
                                .header("X-File-Name", "intrusion.pdf")
                                .header("X-File-Type", "DOCUMENT")
                                .header("X-Attachment-Category", "AVANT_INTERVENTION")
                                .POST(HttpRequest.BodyPublishers.ofByteArray(pdf)).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (foreignUpload.statusCode() != 403) {
                    throw new AssertionError("Foreign citizen upload must return 403, got " + foreignUpload.statusCode());
                }

                HttpResponse<String> httpList = http.send(
                        HttpRequest.newBuilder(URI.create(signalementPath))
                                .header("Authorization", "Bearer " + httpToken).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (httpList.statusCode() != 200 || !httpList.body().contains("preuve-http.pdf")
                        || httpList.body().contains("cheminFichier")) {
                    throw new AssertionError("HTTP attachment listing is invalid or leaks private paths: " + httpList.body());
                }

                HttpResponse<byte[]> httpDownload = http.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/pieces-jointes/" + httpAttachmentId + "/download"))
                                .header("Authorization", "Bearer " + httpToken).GET().build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                if (httpDownload.statusCode() != 200
                        || !java.util.Arrays.equals(pdf, httpDownload.body())
                        || !httpDownload.headers().firstValue("Content-Disposition").orElse("").contains("preuve-http.pdf")) {
                    throw new AssertionError("HTTP attachment download failed or returned incorrect content.");
                }

                HttpResponse<Void> httpUpdate = http.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/pieces-jointes/" + httpAttachmentId))
                                .header("Authorization", "Bearer " + httpToken)
                                .header("Content-Type", "application/json")
                                .method("PATCH", HttpRequest.BodyPublishers.ofString(
                                        "{\"description\":\"Description HTTP corrigée\"}")).build(),
                        HttpResponse.BodyHandlers.discarding());
                if (httpUpdate.statusCode() != 204) {
                    throw new AssertionError("HTTP attachment description update failed: " + httpUpdate.statusCode());
                }

                HttpResponse<String> httpListAfterUpdate = http.send(
                        HttpRequest.newBuilder(URI.create(signalementPath))
                                .header("Authorization", "Bearer " + httpToken).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (!httpListAfterUpdate.body().contains("Description HTTP corrigée")) {
                    throw new AssertionError("HTTP description update was not visible in the listing.");
                }

                HttpResponse<Void> httpDelete = http.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/pieces-jointes/" + httpAttachmentId))
                                .header("Authorization", "Bearer " + httpToken).DELETE().build(),
                        HttpResponse.BodyHandlers.discarding());
                if (httpDelete.statusCode() != 204) {
                    throw new AssertionError("HTTP attachment deletion failed: " + httpDelete.statusCode());
                }

                HttpResponse<Void> repeatedDelete = http.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/pieces-jointes/" + httpAttachmentId))
                                .header("Authorization", "Bearer " + httpToken).DELETE().build(),
                        HttpResponse.BodyHandlers.discarding());
                if (repeatedDelete.statusCode() != 404) {
                    throw new AssertionError("Deleting a missing attachment must return 404, got "
                            + repeatedDelete.statusCode());
                }
            }

            // Vérifie le contrat HTTP de création : 201 à la première requête,
            // puis 200 avec le même identifiant lors du rejeu idempotent.
            QuestionnaireService httpQuestionnaire = new QuestionnaireService();
            CreationSignalementService httpCreationService = new CreationSignalementService(
                    connections, storage, httpAuth.contexteAuthentification(),
                    new ZoneGeographiqueService(zoneDao), httpQuestionnaire, message -> { });
            UUID httpOperation = UUID.randomUUID();
            List<java.util.Map<String, String>> httpAnswers = List.of(
                    java.util.Map.of("codeQuestion", "Q01", "valeurReponse", "LIMITE"),
                    java.util.Map.of("codeQuestion", "Q02", "valeurReponse", "MOINS_24H"),
                    java.util.Map.of("codeQuestion", "Q03", "valeurReponse", "POINT_LOCALISE"),
                    java.util.Map.of("codeQuestion", "Q04", "valeurReponse", "AUCUN_DANGER"),
                    java.util.Map.of("codeQuestion", "Q05", "valeurReponse", "DE_UN_A_CINQ"),
                    java.util.Map.of("codeQuestion", "Q06", "valeurReponse", "STABLE_OU_AMELIORE"));
            String httpCreationPayload = new ObjectMapper().writeValueAsString(java.util.Map.of(
                    "idOperation", httpOperation.toString(),
                    "titre", "Création HTTP intégrée",
                    "description", "Vérification du endpoint HTTP et de son idempotence.",
                    "typeProbleme", "NID_DE_POULE",
                    "latitude", LATITUDE,
                    "longitude", LONGITUDE,
                    "creeAnonymement", false,
                    "reponsesQuestionnaire", httpAnswers));
            try (ServeurHttpBackend creationServer = new ServeurHttpBackend(
                    httpAuth, null, null, null, httpCreationService, httpQuestionnaire,
                    new InetSocketAddress("127.0.0.1", 0))) {
                creationServer.demarrer();
                HttpClient creationClient = HttpClient.newHttpClient();
                URI creationUri = URI.create("http://127.0.0.1:" + creationServer.getPort()
                        + "/api/signalements/creation");
                HttpRequest creationRequest = HttpRequest.newBuilder(creationUri)
                        .header("Authorization", "Bearer " + httpToken)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(httpCreationPayload))
                        .build();
                HttpResponse<String> firstCreation = creationClient.send(
                        creationRequest, HttpResponse.BodyHandlers.ofString());
                if (firstCreation.statusCode() != 201) {
                    throw new AssertionError("HTTP creation must return 201, got "
                            + firstCreation.statusCode() + " " + firstCreation.body());
                }
                long httpCreatedId = new ObjectMapper().readTree(firstCreation.body())
                        .get("idSignalement").asLong();
                HttpResponse<String> replayCreation = creationClient.send(
                        creationRequest, HttpResponse.BodyHandlers.ofString());
                if (replayCreation.statusCode() != 200) {
                    throw new AssertionError("HTTP idempotent replay must return 200, got "
                            + replayCreation.statusCode() + " " + replayCreation.body());
                }
                var replayJson = new ObjectMapper().readTree(replayCreation.body());
                if (replayJson.get("idSignalement").asLong() != httpCreatedId
                        || !replayJson.get("dejaCree").asBoolean()) {
                    throw new AssertionError("HTTP idempotent replay did not return the original creation.");
                }
                try (Connection connection = connections.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT COUNT(*) FROM signalement WHERE id_operation = ?")) {
                    statement.setString(1, httpOperation.toString());
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != 1) {
                            throw new AssertionError("HTTP idempotent replay inserted duplicate signalements.");
                        }
                    }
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

    private static void assertDecision(Connection connection, long signalementId, String expectedStatus,
                                        long expectedActorId, String expectedComment, int expectedHistoryCount)
            throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT statut FROM signalement WHERE id_signalement = ?")) {
            statement.setLong(1, signalementId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next() || !expectedStatus.equals(rs.getString(1))) {
                    throw new AssertionError("Signalement status mismatch for " + signalementId);
                }
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id_utilisateur, commentaire, nouveau_statut FROM historique_statut "
                        + "WHERE id_signalement = ? ORDER BY id_historique DESC LIMIT 1")) {
            statement.setLong(1, signalementId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next() || rs.getLong("id_utilisateur") != expectedActorId
                        || !expectedComment.equals(rs.getString("commentaire"))
                        || !expectedStatus.equals(rs.getString("nouveau_statut"))) {
                    throw new AssertionError("Decision history does not match the authenticated administrator.");
                }
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM historique_statut WHERE id_signalement = ?")) {
            statement.setLong(1, signalementId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next() || rs.getInt(1) != expectedHistoryCount) {
                    throw new AssertionError("Unexpected history row count for signalement " + signalementId);
                }
            }
        }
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
