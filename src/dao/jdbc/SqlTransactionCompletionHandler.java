package dao.jdbc;

import java.sql.Connection;

/**
 * Callback exécuté sur la même connexion après COMMIT ou ROLLBACK et avant close().
 * Le handler doit traiter lui-même les erreurs de libération de ressources et
 * invalider la connexion si son état de session devient incertain.
 */
@FunctionalInterface
public interface SqlTransactionCompletionHandler {
    void afterCompletion(Connection connection, boolean commitConfirmed, boolean rollbackConfirmed);
}
