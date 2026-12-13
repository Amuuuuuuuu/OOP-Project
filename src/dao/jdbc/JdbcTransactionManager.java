package dao.jdbc;

import config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Gère le cycle de vie des transactions JDBC.
 *
 * Tous les DAO utilisés pendant une transaction doivent recevoir la même
 * Connection fournie à SqlTransaction. Les DAO ne doivent ni ouvrir ni fermer
 * cette Connection eux-mêmes.
 */
public final class JdbcTransactionManager {

    /**
     * Exécute une opération atomique.
     *
     * - COMMIT si l'opération se termine normalement.
     * - ROLLBACK si une SQLException, une RuntimeException ou une Error survient.
     * - Ferme toujours la Connection à la fin de l'opération.
     *
     * Les transactions imbriquées ne sont pas prises en charge.
     */
    public <T> T executeInTransaction(SqlTransaction<T> operation) throws SQLException {
        Objects.requireNonNull(operation, "L'opération transactionnelle est obligatoire.");

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                T result = operation.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException | Error exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }
}
