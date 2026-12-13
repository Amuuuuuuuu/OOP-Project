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
        String url = System.getenv(URL_ENV);
        if (url == null || url.isBlank()) {
            throw new SQLException(
                    "Variable d'environnement obligatoire : " + URL_ENV
                            + " (aucune base par défaut ne sera sélectionnée)."
            );
        }
        url = url.trim();
        if (!url.startsWith("jdbc:mysql://")) {
            throw new SQLException(URL_ENV + " doit être une URL JDBC MySQL valide.");
        }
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

}
