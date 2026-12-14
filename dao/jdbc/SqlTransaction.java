package dao.jdbc;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Opération exécutée dans une transaction JDBC.
 *
 * La Connection est fournie par le TransactionManager et ne doit pas être
 * fermée par l'opération appelante.
 */
@FunctionalInterface
public interface SqlTransaction<T> {

    T execute(Connection connection) throws SQLException;
}
