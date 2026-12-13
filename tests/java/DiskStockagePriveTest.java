import model.enums.TypeFichier;
import service.stockage.DiskStockagePrive;
import service.stockage.EtatManifesteFichier;
import service.stockage.FichierEntrant;
import service.stockage.ManifesteFichier;
import service.stockage.VerrouTentative;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

public class DiskStockagePriveTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("civitrack-storage-test-");
        try {
            Path externalRoot = root.resolve("external-root-target");
            Files.createDirectory(externalRoot);
            Path rootLink = root.resolve("root-link");
            Files.createSymbolicLink(rootLink, externalRoot);
            boolean symlinkRootRejected = false;
            try {
                new DiskStockagePrive(rootLink, Duration.ofMinutes(2), 1024 * 1024, 5);
            } catch (java.io.IOException expected) {
                symlinkRootRejected = true;
            }
            assert symlinkRootRejected;

            DiskStockagePrive storage = new DiskStockagePrive(
                    root, Duration.ofMinutes(2), 1024 * 1024, 5);

            UUID operation = UUID.randomUUID();
            UUID attempt = UUID.randomUUID();

            UUID stagingSymlinkAttempt = UUID.randomUUID();
            Path externalManifestTarget = root.resolve("external-manifest-target.txt");
            Files.writeString(externalManifestTarget, "must not be overwritten");
            Path legacyStagingLink = root.resolve("manifests")
                    .resolve(stagingSymlinkAttempt + ".writing");
            Files.createSymbolicLink(legacyStagingLink, externalManifestTarget);
            storage.preparer(UUID.randomUUID(), stagingSymlinkAttempt, "symlink-test",
                    List.of(new FichierEntrant("safe.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream("safe".getBytes(StandardCharsets.UTF_8)))));
            assert Files.readString(externalManifestTarget).equals("must not be overwritten");
            storage.abandonner(stagingSymlinkAttempt);
            Files.delete(legacyStagingLink);

            UUID symlinkLockAttempt = UUID.randomUUID();
            Path externalLockTarget = root.resolve("external-lock-target.txt");
            Files.writeString(externalLockTarget, "lock target must stay unchanged");
            Path lockSymlink = root.resolve("locks").resolve(symlinkLockAttempt + ".lock");
            Files.createSymbolicLink(lockSymlink, externalLockTarget);
            boolean symlinkLockRejected = false;
            try {
                storage.essayerVerrouillerTentative(symlinkLockAttempt);
            } catch (java.io.IOException expected) {
                symlinkLockRejected = true;
            }
            assert symlinkLockRejected;
            assert Files.readString(externalLockTarget).equals("lock target must stay unchanged");
            Files.delete(lockSymlink);

            byte[] content = "CiviTrack private attachment".getBytes(StandardCharsets.UTF_8);

            ManifesteFichier prepared = storage.preparer(
                    operation, attempt, "test-session",
                    List.of(new FichierEntrant("preuve.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));

            assert prepared.etat() == EtatManifesteFichier.PREPARE;
            assert prepared.fichiers().size() == 1;
            assert prepared.fichiers().get(0).tailleOctets() == content.length;
            assert storage.verifierLease(attempt).leaseActive(java.time.Instant.now());
            boolean lockRequired = false;
            try { storage.verifierLeaseEtVerrou(attempt); }
            catch (java.io.IOException expected) { lockRequired = true; }
            assert lockRequired;
            assert storage.listerTentatives().contains(attempt);
            assert storage.lireManifeste(attempt).idOperation().equals(operation);

            DiskStockagePrive secondProcessView = new DiskStockagePrive(
                    root, Duration.ofMinutes(2), 1024 * 1024, 5);

            // Le verrou doit rester détenu au-delà d'un appel de méthode.
            try (VerrouTentative ignored = storage.essayerVerrouillerTentative(attempt).orElseThrow()) {
                assert storage.verifierLeaseEtVerrou(attempt).leaseActive(java.time.Instant.now());
                java.util.concurrent.FutureTask<Boolean> concurrentCheck =
                        new java.util.concurrent.FutureTask<>(() ->
                                storage.essayerVerrouillerTentative(attempt).isEmpty());
                Thread concurrent = new Thread(concurrentCheck, "storage-lock-test");
                concurrent.start();
                assert concurrentCheck.get();
                concurrent.join();
            }
            boolean lockReleased = false;
            try { storage.verifierLeaseEtVerrou(attempt); }
            catch (java.io.IOException expected) { lockReleased = true; }
            assert lockReleased;

            try (VerrouTentative ignored = storage.essayerVerrouillerTentative(attempt).orElseThrow()) {
                assert secondProcessView.essayerVerrouillerTentative(attempt).isEmpty();
            }
            try (VerrouTentative ignored = storage.essayerVerrouillerTentative(attempt).orElseThrow()) {
                assert ignored.idTentative().equals(attempt);
            }


            ManifesteFichier promoted = storage.promouvoir(attempt);
            assert promoted.etat() == EtatManifesteFichier.PROMOTION_EN_COURS;
            // La promotion répétée doit être idempotente.
            ManifesteFichier promotedAgain = storage.promouvoir(attempt);
            assert promotedAgain.etat() == EtatManifesteFichier.PROMOTION_EN_COURS;

            Path finalDirectory = root.resolve("final").resolve(attempt.toString());
            try (var files = Files.list(finalDirectory)) {
                Path finalFile = files.findFirst().orElseThrow();
                assert java.util.Arrays.equals(Files.readAllBytes(finalFile), content);
            }

            String finalKey = promoted.fichiers().get(0).cleFinale();
            try (var downloaded = storage.ouvrirFichierFinal(finalKey)) {
                assert java.util.Arrays.equals(downloaded.readAllBytes(), content);
            }
            boolean temporaryReadRejected = false;
            try { storage.ouvrirFichierFinal(promoted.fichiers().get(0).cleTemporaire()); }
            catch (java.io.IOException expected) { temporaryReadRejected = true; }
            assert temporaryReadRejected;
            boolean traversalReadRejected = false;
            try { storage.ouvrirFichierFinal("../secret"); }
            catch (java.io.IOException expected) { traversalReadRejected = true; }
            assert traversalReadRejected;
            storage.finaliser(attempt);
            assert !Files.exists(root.resolve("manifests").resolve(attempt + ".properties"));
            try (var files = Files.list(finalDirectory)) {
                assert files.count() == 1;
            }
            storage.supprimerFichierFinal(finalKey);
            assert !Files.exists(finalDirectory);

            boolean traversalRejected = false;
            try {
                storage.supprimerFichierFinal("../tmp/foreign-file");
            } catch (java.io.IOException expected) {
                traversalRejected = true;
            }
            assert traversalRejected;

            UUID uncertainAttempt = UUID.randomUUID();
            storage.preparer(UUID.randomUUID(), uncertainAttempt, "test-session",
                    List.of(new FichierEntrant("preuve-2.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            storage.promouvoir(uncertainAttempt);
            storage.marquerCommitIncertain(uncertainAttempt);
            boolean uncertainProtected = false;
            try {
                storage.finaliser(uncertainAttempt);
            } catch (java.io.IOException expected) {
                uncertainProtected = true;
            }
            assert uncertainProtected;
            boolean leaseRenewalProtected = false;
            try {
                storage.renouvelerLease(uncertainAttempt);
            } catch (java.io.IOException expected) {
                leaseRenewalProtected = true;
            }
            assert leaseRenewalProtected;
            Path uncertainManifest = root.resolve("manifests").resolve(uncertainAttempt + ".properties");
            assert Files.exists(uncertainManifest);

            // Simule une reprise avec une nouvelle instance : le manifeste est relu depuis le disque.
            DiskStockagePrive restartedStorage = new DiskStockagePrive(
                    root, Duration.ofMinutes(2), 1024 * 1024, 5);
            try (VerrouTentative originalProcessLock =
                         storage.essayerVerrouillerTentative(attempt).orElseThrow()) {
                assert restartedStorage.essayerVerrouillerTentative(attempt).isEmpty();
            }
            try (VerrouTentative restartedProcessLock =
                         restartedStorage.essayerVerrouillerTentative(attempt).orElseThrow()) {
                assert restartedProcessLock.idTentative().equals(attempt);
            }
            Path uncertainFinalDirectory = root.resolve("final").resolve(uncertainAttempt.toString());
            restartedStorage.reconcilierCommitIncertain(uncertainAttempt, true);
            assert !Files.exists(uncertainManifest);
            try (var files = Files.list(uncertainFinalDirectory)) {
                assert files.count() == 1;
            }

            UUID rolledBackAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), rolledBackAttempt, "test-session",
                    List.of(new FichierEntrant("preuve-rollback.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            restartedStorage.promouvoir(rolledBackAttempt);
            restartedStorage.marquerCommitIncertain(rolledBackAttempt);
            Path rollbackFinalDirectory = root.resolve("final").resolve(rolledBackAttempt.toString());
            restartedStorage.reconcilierCommitIncertain(rolledBackAttempt, false);
            assert !Files.exists(root.resolve("manifests").resolve(rolledBackAttempt + ".properties"));
            assert !Files.exists(rollbackFinalDirectory);

            UUID heartbeatAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), heartbeatAttempt, "heartbeat-test",
                    List.of(new FichierEntrant("heartbeat.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            try (VerrouTentative ignored = restartedStorage.essayerVerrouillerTentative(heartbeatAttempt).orElseThrow();
                 service.stockage.SurveillanceLeaseStockage heartbeat =
                         service.stockage.SurveillanceLeaseStockage.demarrer(
                                 restartedStorage, heartbeatAttempt, Duration.ofMillis(100))) {
                Thread.sleep(650);
                heartbeat.verifierSante();
                assert restartedStorage.verifierLease(heartbeatAttempt).leaseActive(java.time.Instant.now());
            }
            restartedStorage.abandonner(heartbeatAttempt);

            UUID recoverableAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), recoverableAttempt, "recovery-test",
                    List.of(new FichierEntrant("recover.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            ManifesteFichier recoverable = restartedStorage.promouvoir(recoverableAttempt);
            String recoverableKey = recoverable.fichiers().get(0).cleFinale();
            Path recoverableFinal = root.resolve(recoverableKey);
            Path recoverableTemp = root.resolve(recoverable.fichiers().get(0).cleTemporaire());
            Files.move(recoverableFinal, recoverableTemp);
            restartedStorage.reconcilierApresLecturePrimaire(recoverableAttempt, List.of(recoverableKey), List.of());
            assert Files.exists(recoverableFinal);
            assert !Files.exists(root.resolve("manifests").resolve(recoverableAttempt + ".properties"));

            UUID unreferencedAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), unreferencedAttempt, "recovery-test",
                    List.of(new FichierEntrant("unreferenced.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            restartedStorage.reconcilierApresLecturePrimaire(unreferencedAttempt, List.of(), List.of());
            assert !Files.exists(root.resolve("manifests").resolve(unreferencedAttempt + ".properties"));

            UUID ambiguousAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), ambiguousAttempt, "recovery-test",
                    List.of(
                            new FichierEntrant("one.txt", TypeFichier.DOCUMENT, new ByteArrayInputStream(content)),
                            new FichierEntrant("two.txt", TypeFichier.DOCUMENT, new ByteArrayInputStream(content))));
            ManifesteFichier ambiguous = restartedStorage.promouvoir(ambiguousAttempt);
            boolean ambiguityPreserved = false;
            try {
                restartedStorage.reconcilierApresLecturePrimaire(ambiguousAttempt,
                        List.of(ambiguous.fichiers().get(0).cleFinale()), List.of());
            } catch (java.io.IOException expected) {
                ambiguityPreserved = true;
            }
            assert ambiguityPreserved;
            assert Files.exists(root.resolve("manifests").resolve(ambiguousAttempt + ".properties"));

            UUID externallyReferencedAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), externallyReferencedAttempt, "recovery-test",
                    List.of(new FichierEntrant("shared.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            ManifesteFichier externallyReferenced = restartedStorage.promouvoir(externallyReferencedAttempt);
            String externallyReferencedKey = externallyReferenced.fichiers().get(0).cleFinale();
            boolean foreignReferencePreserved = false;
            try {
                restartedStorage.reconcilierApresLecturePrimaire(
                        externallyReferencedAttempt, List.of(), List.of(externallyReferencedKey));
            } catch (java.io.IOException expected) {
                foreignReferencePreserved = true;
            }
            assert foreignReferencePreserved;
            assert Files.exists(root.resolve(externallyReferencedKey));
            assert Files.exists(root.resolve("manifests").resolve(externallyReferencedAttempt + ".properties"));

            DiskStockagePrive slowPreparationStorage = new DiskStockagePrive(
                    root.resolve("slow-preparation"), Duration.ofSeconds(2), 1024 * 1024, 5);
            UUID slowPreparationAttempt = UUID.randomUUID();
            java.util.concurrent.CountDownLatch copyStarted = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.CountDownLatch allowCopy = new java.util.concurrent.CountDownLatch(1);
            java.io.InputStream slowStream = new java.io.InputStream() {
                private boolean sent;
                @Override public int read() { return -1; }
                @Override public int read(byte[] buffer, int offset, int length) throws java.io.IOException {
                    if (sent) return -1;
                    sent = true;
                    copyStarted.countDown();
                    try {
                        if (!allowCopy.await(5, java.util.concurrent.TimeUnit.SECONDS)) {
                            throw new java.io.IOException("Timed out waiting for copy release.");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new java.io.IOException("Slow test stream interrupted.", e);
                    }
                    java.util.Arrays.fill(buffer, offset, offset + 32, (byte) 65);
                    return 32;
                }
            };
            java.util.concurrent.FutureTask<ManifesteFichier> preparationTask =
                    new java.util.concurrent.FutureTask<>(() -> slowPreparationStorage.preparer(
                            UUID.randomUUID(), slowPreparationAttempt, "slow-preparation",
                            List.of(new FichierEntrant("slow.txt", TypeFichier.DOCUMENT, slowStream))));
            Thread preparationThread = new Thread(preparationTask, "slow-storage-preparation-test");
            preparationThread.start();
            assert copyStarted.await(3, java.util.concurrent.TimeUnit.SECONDS);
            Thread.sleep(2500);
            ManifesteFichier duringPreparation = slowPreparationStorage.lireManifeste(slowPreparationAttempt);
            assert duringPreparation.etat() == EtatManifesteFichier.PREPARATION_EN_COURS;
            assert duringPreparation.fichiers().size() == 1;
            assert duringPreparation.fichiers().get(0).tailleOctets() == 0;
            assert duringPreparation.leaseActive(java.time.Instant.now());
            allowCopy.countDown();
            ManifesteFichier slowPrepared = preparationTask.get(5, java.util.concurrent.TimeUnit.SECONDS);
            assert slowPrepared.leaseActive(java.time.Instant.now());
            assert slowPrepared.fichiers().get(0).tailleOctets() == 32;
            slowPreparationStorage.abandonner(slowPreparationAttempt);

            UUID abandonedAttempt = UUID.randomUUID();
            restartedStorage.preparer(UUID.randomUUID(), abandonedAttempt, "test-session",
                    List.of(new FichierEntrant("preuve-abandon.txt", TypeFichier.DOCUMENT,
                            new ByteArrayInputStream(content))));
            Path abandonedTmp = root.resolve("tmp").resolve(abandonedAttempt.toString());
            Path untrackedFile = abandonedTmp.resolve("orphan.bin");
            Files.writeString(untrackedFile, "orphan");
            boolean untrackedProtected = false;
            try {
                restartedStorage.abandonner(abandonedAttempt);
            } catch (java.io.IOException expected) {
                untrackedProtected = true;
            }
            assert untrackedProtected;
            assert Files.exists(untrackedFile);
            assert Files.exists(root.resolve("manifests").resolve(abandonedAttempt + ".properties"));
            Files.delete(untrackedFile);
            restartedStorage.abandonner(abandonedAttempt);
            assert !Files.exists(abandonedTmp);
            assert !Files.exists(root.resolve("final").resolve(abandonedAttempt.toString()));
            assert !Files.exists(root.resolve("manifests").resolve(abandonedAttempt + ".properties"));

            System.out.println("DiskStockagePriveTest: OK");
        } finally {
            try (var paths = Files.walk(root)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                });
            }
        }
    }
}
