package service.stockage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

/** Configuration locale du stockage privé du Backend via variables d'environnement. */
public final class ConfigurationStockagePrive {
    public static final String ENV_ROOT = "CIVITRACK_STORAGE_ROOT";
    public static final String ENV_MAX_FILE_BYTES = "CIVITRACK_STORAGE_MAX_FILE_BYTES";
    public static final String ENV_MAX_FILES = "CIVITRACK_STORAGE_MAX_FILES";
    public static final String ENV_LEASE_SECONDS = "CIVITRACK_STORAGE_LEASE_SECONDS";
    private static final long DEFAULT_MAX_FILE_BYTES = 10L * 1024 * 1024;
    private static final int DEFAULT_MAX_FILES = 5;
    private static final long DEFAULT_LEASE_SECONDS = 600;

    private ConfigurationStockagePrive() { }

    public static DiskStockagePrive creerDepuisEnvironnement() throws IOException {
        return creer(System.getenv(), Path.of(System.getProperty("user.home")));
    }

    static DiskStockagePrive creer(Map<String, String> env, Path home) throws IOException {
        if (env == null || home == null) throw new IllegalArgumentException("Configuration obligatoire.");
        String configuredRoot = env.get(ENV_ROOT);
        Path root = configuredRoot == null || configuredRoot.isBlank()
                ? home.resolve(".civitrack").resolve("storage") : Path.of(configuredRoot.trim());
        long maxBytes = lireLong(env, ENV_MAX_FILE_BYTES, DEFAULT_MAX_FILE_BYTES);
        int maxFiles = lireInt(env, ENV_MAX_FILES, DEFAULT_MAX_FILES);
        long leaseSeconds = lireLong(env, ENV_LEASE_SECONDS, DEFAULT_LEASE_SECONDS);
        if (maxBytes <= 0 || maxFiles <= 0 || leaseSeconds <= 0)
            throw new IllegalArgumentException("Les limites du stockage doivent être positives.");
        return new DiskStockagePrive(root, Duration.ofSeconds(leaseSeconds), maxBytes, maxFiles);
    }

    private static long lireLong(Map<String, String> env, String key, long fallback) {
        String value = env.get(key);
        if (value == null || value.isBlank()) return fallback;
        try { return Long.parseLong(value.trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Valeur invalide pour " + key, e); }
    }

    private static int lireInt(Map<String, String> env, String key, int fallback) {
        String value = env.get(key);
        if (value == null || value.isBlank()) return fallback;
        try { return Integer.parseInt(value.trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Valeur invalide pour " + key, e); }
    }
}
