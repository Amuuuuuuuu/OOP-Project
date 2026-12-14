import model.enums.TypeFichier;
import service.ReconciliationService;
import service.stockage.DiskStockagePrive;
import service.stockage.FichierEntrant;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class ReconciliationServiceTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("civitrack-reconciliation-test-");
        try {
            DiskStockagePrive storage = new DiskStockagePrive(
                    root, Duration.ofSeconds(2), 1024 * 1024, 5);

            UUID abandoned = UUID.randomUUID();
            storage.preparer(UUID.randomUUID(), abandoned, "test",
                    List.of(new FichierEntrant("orphan.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream("orphan".getBytes(java.nio.charset.StandardCharsets.UTF_8)))));
            Thread.sleep(2100);

            AtomicInteger openedConnections = new AtomicInteger();
            AtomicBoolean closed = new AtomicBoolean();
            Connection noSignalement = fakeConnection(false, closed);
            List<String> logs = new ArrayList<>();
            ReconciliationService service = new ReconciliationService(
                    storage, () -> {
                        openedConnections.incrementAndGet();
                        return noSignalement;
                    }, logs::add);

            ReconciliationService.RapportReconciliation report = service.reconcilier();
            assert report.manifestesExamines() == 1;
            assert report.tentativesTraitees() == 1;
            assert report.erreurs() == 0;
            assert openedConnections.get() == 1;
            assert closed.get();
            assert !Files.exists(root.resolve("manifests").resolve(abandoned + ".properties"));

            UUID unreadable = UUID.randomUUID();
            storage.preparer(UUID.randomUUID(), unreadable, "test",
                    List.of(new FichierEntrant("keep.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream("keep".getBytes(java.nio.charset.StandardCharsets.UTF_8)))));
            Thread.sleep(2100);

            AtomicBoolean errorConnectionClosed = new AtomicBoolean();
            Connection sqlFailure = fakeConnection(true, errorConnectionClosed);
            ReconciliationService failureService = new ReconciliationService(
                    storage, () -> sqlFailure, logs::add);
            ReconciliationService.RapportReconciliation failureReport = failureService.reconcilier();
            assert failureReport.erreurs() == 1;
            assert errorConnectionClosed.get();
            assert Files.exists(root.resolve("manifests").resolve(unreadable + ".properties"));
            assert Files.exists(root.resolve("tmp").resolve(unreadable.toString()));

            UUID periodique = UUID.randomUUID();
            storage = new DiskStockagePrive(root, Duration.ofMillis(20), 1024 * 1024, 5);
            storage.preparer(UUID.randomUUID(), periodique, "test",
                    List.of(new FichierEntrant("periodic.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream("periodic".getBytes(java.nio.charset.StandardCharsets.UTF_8)))));
            AtomicBoolean periodicConnectionClosed = new AtomicBoolean();
            ReconciliationService periodicService = new ReconciliationService(
                    storage, () -> fakeConnection(false, periodicConnectionClosed), logs::add);
            periodicService.demarrerPeriodiquement(Duration.ofMillis(50));
            Path periodicManifest = root.resolve("manifests").resolve(periodique + ".properties");
            long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(3);
            while (Files.exists(periodicManifest) && System.nanoTime() < deadline) {
                Thread.sleep(20);
            }
            periodicService.close();
            assert !Files.exists(periodicManifest) : "Le passage périodique n'a pas réconcilié le manifeste expiré.";
            assert periodicConnectionClosed.get();

            System.out.println("ReconciliationServiceTest: OK");
        } finally {
            try (var paths = Files.walk(root)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                });
            }
        }
    }

    private static Connection fakeConnection(boolean failSignalementRead, AtomicBoolean closed) {
        return (Connection) Proxy.newProxyInstance(
                ReconciliationServiceTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    return switch (method.getName()) {
                        case "prepareStatement" -> fakeStatement((String) args[0], failSignalementRead);
                        case "close" -> { closed.set(true); yield null; }
                        case "isClosed" -> closed.get();
                        case "abort" -> { closed.set(true); yield null; }
                        case "toString" -> "FakeReconciliationConnection";
                        default -> defaultValue(method.getReturnType());
                    };
                });
    }

    private static PreparedStatement fakeStatement(String sql, boolean failSignalementRead) {
        return (PreparedStatement) Proxy.newProxyInstance(
                ReconciliationServiceTest.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("executeQuery")) {
                        if (sql.contains("FROM signalement") && failSignalementRead) {
                            throw new java.sql.SQLException("Simulated primary database read failure");
                        }
                        return fakeResultSet(sql.contains("GET_LOCK") || sql.contains("RELEASE_LOCK"));
                    }
                    if (method.getName().equals("toString")) return sql;
                    return defaultValue(method.getReturnType());
                });
    }

    private static ResultSet fakeResultSet(boolean hasOneRow) {
        AtomicBoolean consumed = new AtomicBoolean();
        return (ResultSet) Proxy.newProxyInstance(
                ReconciliationServiceTest.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "next" -> hasOneRow && consumed.compareAndSet(false, true);
                    case "getInt" -> 1;
                    case "wasNull" -> false;
                    case "toString" -> "FakeReconciliationResultSet";
                    default -> defaultValue(method.getReturnType());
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
}
