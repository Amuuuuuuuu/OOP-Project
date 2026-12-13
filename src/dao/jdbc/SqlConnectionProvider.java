package dao.jdbc;

import java.sql.Connection;
import java.sql.SQLException;

/** Fournit une connexion JDBC au gestionnaire de transactions. */
@FunctionalInterface
public interface SqlConnectionProvider {
    Connection getConnection() throws SQLException;
}
