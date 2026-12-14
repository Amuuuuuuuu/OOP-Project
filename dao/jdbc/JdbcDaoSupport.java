package dao.jdbc;

import config.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;

/** Support commun aux DAO JDBC et gestion des connexions partagées. */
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

    protected final boolean hasSharedConnection() {
        return sharedConnection != null;
    }

    protected final <T> T withConnection(SqlWork<T> work) throws SQLException {
        if (sharedConnection != null) {
            return work.execute(sharedConnection);
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            return work.execute(connection);
        }
    }
}
