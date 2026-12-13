package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Centralise la création des connexions JDBC vers la base MySQL de CiviTrack.
 *
 * <p>Les paramètres de connexion sont fournis par variables d'environnement :
 * CIVITRACK_DB_URL, CIVITRACK_DB_USER et CIVITRACK_DB_PASSWORD.
 * Aucun identifiant sensible n'est stocké dans le code source.</p>
 *
 * <p>Chaque appel à {@link #getConnection()} ouvre une nouvelle connexion.
 * La connexion doit être fermée par le code appelant, de préférence avec
 * un bloc try-with-resources.</p>
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/civitrack"
                    + "?connectionTimeZone=SERVER"
                    + "&forceConnectionTimeZoneToSession=false"
                    + "&useUnicode=true"
                    + "&characterEncoding=UTF-8";

    private static final String URL_ENV = "CIVITRACK_DB_URL";
    private static final String USER_ENV = "CIVITRACK_DB_USER";
    private static final String PASSWORD_ENV = "CIVITRACK_DB_PASSWORD";

    private DatabaseConnection() {
        // Classe utilitaire : empêcher l'instanciation.
    }

    /**
     * Ouvre une connexion JDBC à la base de données CiviTrack.
     *
     * @return une nouvelle connexion ouverte
     * @throws SQLException si la configuration est absente ou si la connexion échoue
     */
    public static Connection getConnection() throws SQLException {
        String url = getEnvironmentValue(URL_ENV, DEFAULT_URL);
        String user = getEnvironmentValue(USER_ENV, null);
        String password = System.getenv(PASSWORD_ENV);

        if (user == null || user.isBlank()) {
            throw new SQLException(
                    "Variable d'environnement manquante ou vide : " + USER_ENV
            );
        }

        if (password == null) {
            throw new SQLException(
                    "Variable d'environnement manquante : " + PASSWORD_ENV
            );
        }

        return DriverManager.getConnection(url, user, password);
    }

    private static String getEnvironmentValue(String variableName, String defaultValue) {
        String value = System.getenv(variableName);

        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.trim();
    }
}
