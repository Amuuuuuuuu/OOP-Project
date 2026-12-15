import config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnectionTest {

    public static void main(String[] args) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            String database = connection.getCatalog();

            System.out.println("Connection successful!");
            System.out.println("Database: " + database);

            if (!"civitrack_test".equals(database)) {
                throw new SQLException(
                    "Wrong database! Expected civitrack_test, got: " + database
                );
            }

            System.out.println("Database connection test PASSED.");

        } catch (SQLException e) {
            System.err.println("Database connection test FAILED.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
