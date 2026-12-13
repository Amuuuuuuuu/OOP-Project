import dao.jdbc.SqlConnectionProvider;
import model.enums.TypeFichier;
import model.enums.TypeProbleme;
import model.signalement.ReponseQuestionnaire;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import dao.interfaces.ZoneGeographiqueDAO;
import model.geographie.ZoneGeographique;
import model.utilisateur.Citoyen;
import service.*;
import service.stockage.*;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class CreationSignalementServiceTest {
    public static void main(String[] args) throws Exception {
        UUID registeredOperation = UUID.randomUUID();
        Citoyen owner = new Citoyen();
        owner.setId(77);
        NoCallQuestionnaire questionnaire = new NoCallQuestionnaire();

        CreationSignalementService registeredService = service(
                () -> fakeConnection(registeredOperation, false, null),
                fakeStorage(), Optional.of(owner), questionnaire);

        DemandeCreationSignalement deliberatelyInvalid = new DemandeCreationSignalement(
                registeredOperation, null, null, null, null, null,
                null, null, false, null, List.of(), List.of());

        ResultatCreationSignalement replay = registeredService.creer(deliberatelyInvalid);
        assert replay.dejaCree();
        assert replay.idSignalement() == 501;
        assert replay.reference().equals("CT-STORED-501");
        assert questionnaire.calls.get() == 0;

        Citoyen otherCitizen = new Citoyen();
        otherCitizen.setId(88);
        boolean ownerProtected = false;
        try {
            service(() -> fakeConnection(registeredOperation, false, null),
                    fakeStorage(), Optional.of(otherCitizen), new NoCallQuestionnaire())
                    .creer(deliberatelyInvalid);
        } catch (SecurityException expected) {
            ownerProtected = true;
        }
        assert ownerProtected;

        UUID anonymousOperation = UUID.randomUUID();
        String trackingCode = "ABCDEFGHIJKLMNOPQRST";
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(trackingCode.getBytes(StandardCharsets.US_ASCII)));
        AtomicInteger anonymousConnections = new AtomicInteger();
        SqlConnectionProvider anonymousProvider = () -> {
            anonymousConnections.incrementAndGet();
            return fakeConnection(anonymousOperation, true, hash);
        };
        ResultatCreationSignalement anonymousReplay = service(
                anonymousProvider, fakeStorage(), Optional.empty(), new NoCallQuestionnaire())
                .creer(new DemandeCreationSignalement(
                        anonymousOperation, null, null, null, null, null,
                        null, null, false, trackingCode, List.of(), List.of()));
        assert anonymousReplay.dejaCree();
        assert anonymousReplay.creeAnonymement();
        assert anonymousConnections.get() == 2;

        boolean anonymousCodeProtected = false;
        try {
            service(() -> fakeConnection(anonymousOperation, true, hash),
                    fakeStorage(), Optional.empty(), new NoCallQuestionnaire())
                    .creer(new DemandeCreationSignalement(
                            anonymousOperation, null, null, null, null, null,
                            null, null, false, "ZZZZZZZZZZZZZZZZZZZZ", List.of(), List.of()));
        } catch (SecurityException expected) {
            anonymousCodeProtected = true;
        }
        assert anonymousCodeProtected;

        // Une erreur pendant la copie doit déclencher immédiatement l'abandon
        // du manifeste déjà persisté par le port de stockage.
        Citoyen creator = new Citoyen();
        creator.setId(77);
        AtomicBoolean partialManifestAbandoned = new AtomicBoolean();
        CreationSignalementService stagingFailureService = service(
                CreationSignalementServiceTest::emptyConnection,
                fakeStorage(partialManifestAbandoned, true),
                Optional.of(creator),
                new QuestionnaireService());
        List<ReponseQuestionnaire> answers = List.of(
                answer("Q01", "LIMITE"),
                answer("Q02", "MOINS_24H"),
                answer("Q03", "POINT_LOCALISE"),
                answer("Q04", "AUCUN_DANGER"),
                answer("Q05", "DE_UN_A_CINQ"),
                answer("Q06", "STABLE_OU_AMELIORE"));
        DemandeCreationSignalement uploadRequest = new DemandeCreationSignalement(
                UUID.randomUUID(), "Titre valide", "Description valide",
                TypeProbleme.NID_DE_POULE, new BigDecimal("36.8000000"),
                new BigDecimal("10.1800000"), null, null, false, null,
                answers, List.of(new FichierEntrant("photo.pdf", TypeFichier.DOCUMENT,
                        new ByteArrayInputStream("%PDF-1.4\\n".getBytes(StandardCharsets.US_ASCII)))));
        boolean stagingFailureReported = false;
        try {
            stagingFailureService.creer(uploadRequest);
        } catch (IOException expected) {
            stagingFailureReported = true;
        }
        assert stagingFailureReported;
        assert partialManifestAbandoned.get();

        System.out.println("CreationSignalementServiceTest: OK");
    }

    private static CreationSignalementService service(
            SqlConnectionProvider provider,
            StockagePrive storage,
            Optional<model.utilisateur.Utilisateur> actor,
            QuestionnaireService questionnaire) {
        ZoneGeographiqueDAO zoneDAO = (ZoneGeographiqueDAO) Proxy.newProxyInstance(
                CreationSignalementServiceTest.class.getClassLoader(),
                new Class<?>[]{ZoneGeographiqueDAO.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById", "findContainingPoint" -> Optional.empty();
                    case "findChildren" -> List.of();
                    case "contientPoint" -> false;
                    default -> defaultValue(method.getReturnType());
                });
        return new CreationSignalementService(
                provider, storage, () -> actor, new ZoneGeographiqueService(zoneDAO),
                questionnaire, message -> { });
    }

    private static StockagePrive fakeStorage() {
        return fakeStorage(null, false);
    }

    private static StockagePrive fakeStorage(AtomicBoolean abandonCalled, boolean failPreparation) {
        return new StockagePrive() {
            @Override public ManifesteFichier preparer(UUID operation, UUID attempt, String owner,
                                                       List<FichierEntrant> files) throws IOException {
                if (failPreparation) throw new IOException("Simulated failure while copying an upload.");
                throw new UnsupportedOperationException();
            }
            @Override public Optional<VerrouTentative> essayerVerrouillerTentative(UUID id) {
                if (!failPreparation) return Optional.empty();
                return Optional.of(new VerrouTentative() {
                    @Override public UUID idTentative() { return id; }
                    @Override public void close() { }
                });
            }
            @Override public List<UUID> listerTentatives() { return List.of(); }
            @Override public ManifesteFichier lireManifeste(UUID id) throws java.io.IOException {
                throw new java.io.IOException("No manifests in idempotency test");
            }
            @Override public java.io.InputStream ouvrirFichierFinal(String key) { throw new UnsupportedOperationException(); }
            @Override public java.time.Duration intervalleHeartbeat() { return java.time.Duration.ofSeconds(1); }
            @Override public ManifesteFichier renouvelerLease(UUID id) { throw new UnsupportedOperationException(); }
            @Override public ManifesteFichier verifierLease(UUID id) { throw new UnsupportedOperationException(); }
            @Override public ManifesteFichier verifierLeaseEtVerrou(UUID id) { throw new UnsupportedOperationException(); }
            @Override public ManifesteFichier promouvoir(UUID id) { throw new UnsupportedOperationException(); }
            @Override public ManifesteFichier marquerCommitIncertain(UUID id) { throw new UnsupportedOperationException(); }
            @Override public void abandonner(UUID id) throws IOException {
                if (abandonCalled != null) { abandonCalled.set(true); return; }
                throw new UnsupportedOperationException();
            }
            @Override public void supprimerFichierFinal(String key) { throw new UnsupportedOperationException(); }
            @Override public void finaliser(UUID id) { throw new UnsupportedOperationException(); }
            @Override public void reconcilierCommitIncertain(UUID id, boolean confirmed) { throw new UnsupportedOperationException(); }
            @Override public void reconcilierApresLecturePrimaire(UUID id, List<String> own, List<String> external) {
                throw new UnsupportedOperationException();
            }
        };
    }

    private static ReponseQuestionnaire answer(String question, String value) {
        ReponseQuestionnaire answer = new ReponseQuestionnaire();
        answer.setCodeQuestion(question);
        answer.setValeurReponse(value);
        answer.setVersionDefinition("1.0.0");
        return answer;
    }

    private static Connection emptyConnection() {
        return (Connection) Proxy.newProxyInstance(
                CreationSignalementServiceTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "prepareStatement" -> Proxy.newProxyInstance(
                            CreationSignalementServiceTest.class.getClassLoader(),
                            new Class<?>[]{PreparedStatement.class},
                            (statementProxy, statementMethod, statementArgs) -> {
                                if (statementMethod.getName().equals("executeQuery")) {
                                    AtomicBoolean consumed = new AtomicBoolean();
                                    return Proxy.newProxyInstance(
                                            CreationSignalementServiceTest.class.getClassLoader(),
                                            new Class<?>[]{ResultSet.class},
                                            (resultProxy, resultMethod, resultArgs) ->
                                                    resultMethod.getName().equals("next")
                                                            ? consumed.compareAndSet(false, true)
                                                            : defaultValue(resultMethod.getReturnType()));
                                }
                                return defaultValue(statementMethod.getReturnType());
                            });
                    case "close" -> null;
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Connection fakeConnection(UUID operation, boolean anonymous, String trackingHash) {
        AtomicBoolean closed = new AtomicBoolean();
        return (Connection) Proxy.newProxyInstance(
                CreationSignalementServiceTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "prepareStatement" -> fakeStatement((String) args[0], operation, anonymous, trackingHash);
                    case "close" -> { closed.set(true); yield null; }
                    case "isClosed" -> closed.get();
                    case "toString" -> "CreationSignalementFakeConnection";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static PreparedStatement fakeStatement(
            String sql, UUID operation, boolean anonymous, String trackingHash) {
        return (PreparedStatement) Proxy.newProxyInstance(
                CreationSignalementServiceTest.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("executeQuery")) {
                        boolean hashQuery = sql.contains("code_suivi_hash");
                        return fakeSignalementResultSet(operation, anonymous, trackingHash, hashQuery);
                    }
                    if (method.getName().equals("toString")) return sql;
                    return defaultValue(method.getReturnType());
                });
    }

    private static ResultSet fakeSignalementResultSet(
            UUID operation, boolean anonymous, String trackingHash, boolean hashQuery) {
        AtomicBoolean consumed = new AtomicBoolean();
        AtomicBoolean lastWasNull = new AtomicBoolean();
        return (ResultSet) Proxy.newProxyInstance(
                CreationSignalementServiceTest.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    String column = args != null && args.length > 0 && args[0] instanceof String s ? s : "";
                    return switch (method.getName()) {
                        case "next" -> consumed.compareAndSet(false, true);
                        case "wasNull" -> lastWasNull.get();
                        case "getLong" -> {
                            Object value = switch (column) {
                                case "id_signalement" -> 501L;
                                case "id_citoyen_lie" -> anonymous ? null : 77L;
                                case "id_zone" -> 3L;
                                case "id_signalement_original" -> null;
                                default -> 0L;
                            };
                            lastWasNull.set(value == null);
                            yield value == null ? 0L : value;
                        }
                        case "getString" -> {
                            Object value;
                            if (hashQuery) value = trackingHash;
                            else value = switch (column) {
                                case "id_operation" -> operation.toString();
                                case "reference" -> "CT-STORED-501";
                                case "titre" -> "Stored title";
                                case "description" -> "Stored description";
                                case "type_probleme" -> "NID_DE_POULE";
                                case "priorite_suggeree" -> "FAIBLE";
                                case "priorite" -> null;
                                case "statut" -> "EN_ATTENTE_VALIDATION";
                                case "adresse", "code_suivi_hash" -> null;
                                default -> null;
                            };
                            lastWasNull.set(value == null);
                            yield value;
                        }
                        case "getBoolean" -> column.equals("cree_anonymement") && anonymous;
                        case "getBigDecimal" -> column.equals("latitude")
                                ? new BigDecimal("36.8000000") : new BigDecimal("10.1800000");
                        case "getObject" -> LocalDateTime.of(2026, 12, 13, 12, 0);
                        case "toString" -> "CreationSignalementFakeResultSet";
                        default -> defaultValue(method.getReturnType());
                    };
                });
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

    private static final class NoCallQuestionnaire extends QuestionnaireService {
        private final AtomicInteger calls = new AtomicInteger();
        @Override public model.questionnaire.DefinitionQuestionnaire chargerDefinitionActive() {
            calls.incrementAndGet();
            throw new AssertionError("Questionnaire must not be loaded for an idempotent replay.");
        }
    }
}
