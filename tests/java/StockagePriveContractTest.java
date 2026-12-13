import model.enums.TypeFichier;
import service.stockage.EntreeManifesteFichier;
import service.stockage.EtatManifesteFichier;
import service.stockage.FichierEntrant;
import service.stockage.ManifesteFichier;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class StockagePriveContractTest {
    public static void main(String[] args) {
        Instant now = Instant.parse("2026-12-13T10:00:00Z");
        EntreeManifesteFichier entry = new EntreeManifesteFichier(
                "photo.jpg", TypeFichier.IMAGE,
                "tmp/attempt/photo-1.bin", "final/attempt/photo-1.bin",
                12, "a".repeat(64));

        ManifesteFichier manifest = new ManifesteFichier(
                UUID.randomUUID(), UUID.randomUUID(), "backend-session",
                EtatManifesteFichier.PREPARE, now, now, now.plusSeconds(60),
                List.of(entry));

        assert manifest.fichiers().size() == 1;
        assert manifest.leaseActive(now);

        EntreeManifesteFichier planned = new EntreeManifesteFichier(
                "pending.jpg", TypeFichier.IMAGE,
                "tmp/planned/pending.bin", "final/planned/pending.bin",
                0, "0".repeat(64));
        ManifesteFichier preparing = new ManifesteFichier(
                UUID.randomUUID(), UUID.randomUUID(), "backend-session",
                EtatManifesteFichier.PREPARATION_EN_COURS, now, now, now.plusSeconds(60),
                List.of(planned));
        assert preparing.fichiers().get(0).tailleOctets() == 0;
        boolean placeholderRejectedAfterPreparation = false;
        try {
            new ManifesteFichier(
                    preparing.idOperation(), preparing.idTentative(), preparing.proprietaire(),
                    EtatManifesteFichier.PREPARE, now, now, now.plusSeconds(60), List.of(planned));
        } catch (IllegalArgumentException expected) {
            placeholderRejectedAfterPreparation = true;
        }
        assert placeholderRejectedAfterPreparation;
        assert !manifest.leaseActive(now.plusSeconds(60));

        boolean immutable = false;
        try {
            manifest.fichiers().clear();
        } catch (UnsupportedOperationException expected) {
            immutable = true;
        }
        assert immutable;

        boolean traversalRejected = false;
        try {
            new EntreeManifesteFichier("x.jpg", TypeFichier.IMAGE,
                    "tmp/../../secret", "final/x", 1, "b".repeat(64));
        } catch (IllegalArgumentException expected) {
            traversalRejected = true;
        }
        assert traversalRejected;

        boolean pathNameRejected = false;
        try {
            new FichierEntrant("../secret.jpg", TypeFichier.IMAGE,
                    new ByteArrayInputStream(new byte[]{1}));
        } catch (IllegalArgumentException expected) {
            pathNameRejected = true;
        }
        assert pathNameRejected;

        System.out.println("StockagePriveContractTest: OK");
    }
}
