import model.enums.CategoriePieceJointe;
import model.enums.TypeFichier;
import model.utilisateur.Citoyen;
import service.ContexteAuthentification;
import service.PieceJointeService;
import service.stockage.DiskStockagePrive;
import service.stockage.FichierEntrant;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

public class PieceJointeServiceAuthorizationTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("civitrack-piece-service-test-");
        try {
            DiskStockagePrive storage = new DiskStockagePrive(
                    root, Duration.ofMinutes(2), 1024 * 1024, 5);
            PieceJointeService anonymousService = new PieceJointeService(
                    storage, Optional::<model.utilisateur.Utilisateur>empty);
            boolean anonymousRejected = false;
            try {
                anonymousService.ajouter(1, null, CategoriePieceJointe.AVANT_INTERVENTION,
                        null, fichier());
            } catch (SecurityException expected) {
                anonymousRejected = true;
            }
            assert anonymousRejected;
            try (var manifests = Files.list(root.resolve("manifests"))) {
                assert manifests.findAny().isEmpty();
            }

            Citoyen inactive = new Citoyen();
            inactive.setId(42);
            inactive.setActif(false);
            ContexteAuthentification inactiveContext = () -> Optional.of(inactive);
            PieceJointeService inactiveService = new PieceJointeService(storage, inactiveContext);
            boolean inactiveRejected = false;
            try {
                inactiveService.ajouter(1, null, CategoriePieceJointe.AVANT_INTERVENTION,
                        null, fichier());
            } catch (SecurityException expected) {
                inactiveRejected = true;
            }
            assert inactiveRejected;
            try (var manifests = Files.list(root.resolve("manifests"))) {
                assert manifests.findAny().isEmpty();
            }

            System.out.println("PieceJointeServiceAuthorizationTest: OK");
        } finally {
            try (var paths = Files.walk(root)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                });
            }
        }
    }

    private static FichierEntrant fichier() {
        return new FichierEntrant("preuve.txt", TypeFichier.DOCUMENT,
                new ByteArrayInputStream("test".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
