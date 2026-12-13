package dao.jdbc;

import config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Gère le cycle de vie des transactions JDBC.
 *
 * Tous les DAO utilisés pendant une transaction partagent la même Connection.
 * Les transactions imbriquées ne sont pas prises en charge.
 */
public final class JdbcTransactionManager {

    private final SqlConnectionProvider connectionProvider;

    public JdbcTransactionManager() {
        this(DatabaseConnection::getConnection);
    }

    /** Constructeur injectable destiné aux tests et aux environnements contrôlés. */
    public JdbcTransactionManager(SqlConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider, "Le fournisseur de connexions est obligatoire.");
    }

    public <T> T executeInTransaction(SqlTransaction<T> operation) throws SQLException {
        return executeInTransaction(operation, (connection, failure) -> { });
    }

    /**
     * Le handler est appelé si COMMIT lève une SQLException, avant la tentative
     * de ROLLBACK et avant la fermeture de la Connection. Il permet de préserver
     * un manifeste externe en état incertain. Il ne doit jamais supposer que
     * ROLLBACK prouve que COMMIT n'a pas été appliqué.
     */
    public <T> T executeInTransaction(
            SqlTransaction<T> operation,
            SqlCommitFailureHandler commitFailureHandler) throws SQLException {
        Objects.requireNonNull(operation, "L'opération transactionnelle est obligatoire.");
        Objects.requireNonNull(commitFailureHandler, "Le handler d'échec COMMIT est obligatoire.");

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);

            final T result;
            try {
                result = operation.execute(connection);
            } catch (SQLException | RuntimeException | Error exception) {
                rollback(connection, exception);
                throw exception;
            }

            try {
                connection.commit();
                return result;
            } catch (SQLException commitException) {
                try {
                    commitFailureHandler.onCommitFailure(connection, commitException);
                } catch (SQLException | RuntimeException | Error handlerException) {
                    commitException.addSuppressed(handlerException);
                }
                rollback(connection, commitException);
                throw commitException;
            }
        }
    }

    private void rollback(Connection connection, Throwable originalException) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
        }
    }
}
