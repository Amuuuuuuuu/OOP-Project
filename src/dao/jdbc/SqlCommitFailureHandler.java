package dao.jdbc;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Action exécutée lorsque COMMIT échoue, avant la libération de la connexion.
 * L'état de la transaction doit être considéré comme incertain.
 */
@FunctionalInterface
public interface SqlCommitFailureHandler {
    void onCommitFailure(Connection connection, SQLException commitFailure) throws SQLException;
}
