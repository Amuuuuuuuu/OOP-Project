package dao.jdbc;

import config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Support commun aux DAO JDBC.
 *
 * Un DAO construit sans Connection ouvre une connexion par opération et la ferme.
 * Un DAO construit avec une Connection partage celle-ci avec la transaction
 * appelante et ne la ferme jamais.
 */
public abstract class JdbcDaoSupport {

    @FunctionalInterface
    protected interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    private final Connection sharedConnection;

    protected JdbcDaoSupport() {
        this.sharedConnection = null;
    }

    protected JdbcDaoSupport(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("La connexion JDBC ne peut pas être null.");
        }
        this.sharedConnection = connection;
    }

    protected final boolean hasSharedConnection() {\n        return sharedConnection != null;\n    }\n\n    protected final <T> T withConnection(SqlWork<T> work) throws SQLException {
        if (sharedConnection != null) {
            return work.execute(sharedConnection);
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            return work.execute(connection);
        }
    }
}
