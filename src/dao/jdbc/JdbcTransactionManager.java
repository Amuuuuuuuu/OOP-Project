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
        return executeInTransaction(operation, (connection, failure) -> { }, (connection, committed, rolledBack) -> { });
    }

    /**
     * Le handler d'échec COMMIT s'exécute avant ROLLBACK. Le handler de
     * completion s'exécute après COMMIT/ROLLBACK et avant close(), sur la même
     * connexion, afin de libérer les verrous consultatifs de session.
     */
    public <T> T executeInTransaction(
            SqlTransaction<T> operation,
            SqlCommitFailureHandler commitFailureHandler) throws SQLException {
        return executeInTransaction(
                operation, commitFailureHandler, (connection, committed, rolledBack) -> { });
    }

    public <T> T executeInTransaction(
            SqlTransaction<T> operation,
            SqlCommitFailureHandler commitFailureHandler,
            SqlTransactionCompletionHandler completionHandler) throws SQLException {
        Objects.requireNonNull(operation, "L'opération transactionnelle est obligatoire.");
        Objects.requireNonNull(commitFailureHandler, "Le handler d'échec COMMIT est obligatoire.");
        Objects.requireNonNull(completionHandler, "Le handler de completion est obligatoire.");

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);
            boolean completionCalled = false;
            try {
                final T result;
                try {
                    result = operation.execute(connection);
                } catch (SQLException | RuntimeException | Error exception) {
                    boolean rollbackConfirmed = rollback(connection, exception);
                    completionCalled = true;
                    completionHandler.afterCompletion(connection, false, rollbackConfirmed);
                    throw exception;
                }

                try {
                    connection.commit();
                } catch (SQLException commitException) {
                    try {
                        commitFailureHandler.onCommitFailure(connection, commitException);
                    } catch (SQLException | RuntimeException | Error handlerException) {
                        commitException.addSuppressed(handlerException);
                    }
                    boolean rollbackConfirmed = rollback(connection, commitException);
                    completionCalled = true;
                    completionHandler.afterCompletion(connection, false, rollbackConfirmed);
                    throw commitException;
                }

                completionCalled = true;
                completionHandler.afterCompletion(connection, true, false);
                return result;
            } catch (SQLException | RuntimeException | Error exception) {
                if (!completionCalled) {
                    boolean rollbackConfirmed = rollback(connection, exception);
                    completionCalled = true;
                    completionHandler.afterCompletion(connection, false, rollbackConfirmed);
                }
                throw exception;
            }
        }
    }

    private boolean rollback(Connection connection, Throwable originalException) {
        try {
            connection.rollback();
            return true;
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
            return false;
        }
    }
}
