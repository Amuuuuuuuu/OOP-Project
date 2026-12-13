package service.stockage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class ConfigurationStockagePriveTest {
    public static void main(String[] args) throws Exception {
        Path home = Files.createTempDirectory("civitrack-home-");
        try {
            DiskStockagePrive defaults = ConfigurationStockagePrive.creer(Map.of(), home);
            assert defaults != null;
            assert Files.isDirectory(home.resolve(".civitrack/storage/tmp"));

            Path customRoot = home.resolve("private-files");
            DiskStockagePrive custom = ConfigurationStockagePrive.creer(Map.of(
                    ConfigurationStockagePrive.ENV_ROOT, customRoot.toString(),
                    ConfigurationStockagePrive.ENV_MAX_FILE_BYTES, "2048",
                    ConfigurationStockagePrive.ENV_MAX_FILES, "3",
                    ConfigurationStockagePrive.ENV_LEASE_SECONDS, "120"), home);
            assert custom != null && Files.isDirectory(customRoot.resolve("final"));

            boolean invalid = false;
            try { ConfigurationStockagePrive.creer(Map.of(
                    ConfigurationStockagePrive.ENV_MAX_FILES, "0"), home); }
            catch (IllegalArgumentException expected) { invalid = true; }
            assert invalid;

            boolean malformed = false;
            try { ConfigurationStockagePrive.creer(Map.of(
                    ConfigurationStockagePrive.ENV_MAX_FILE_BYTES, "large"), home); }
            catch (IllegalArgumentException expected) { malformed = true; }
            assert malformed;
            System.out.println("ConfigurationStockagePriveTest: OK");
        } finally {
            try (var paths = Files.walk(home)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); }
                    catch (java.io.IOException e) { throw new RuntimeException(e); }
                });
            }
        }
    }
}
