package dao.jdbc;

import dao.interfaces.ServiceDAO;
import model.intervention.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC des colonnes scalaires de la table service. */
public class JdbcServiceDAO extends JdbcDaoSupport implements ServiceDAO {

    public JdbcServiceDAO() {
        super();
    }

    public JdbcServiceDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<Service> findById(long id) throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT id_service, nom, description, email, telephone, actif
                  FROM service
                 WHERE id_service = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapService(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Service> findAllActive() throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT id_service, nom, description, email, telephone, actif
                  FROM service
                 WHERE actif = TRUE
                 ORDER BY nom, id_service
                """;
            List<Service> services = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    services.add(mapService(rs));
                }
            }
            return services;
        });
    }

    @Override
    public long insert(Service service) throws SQLException {
        if (service == null) {
            throw new IllegalArgumentException("Le service ne peut pas être null.");
        }

        return withConnection(connection -> {
            String sql = """
                INSERT INTO service (nom, description, email, telephone, actif)
                VALUES (?, ?, ?, ?, ?)
                """;
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, service.getNom());
                setNullableString(statement, 2, service.getDescription());
                setNullableString(statement, 3, service.getEmail());
                setNullableString(statement, 4, service.getTelephone());
                statement.setBoolean(5, service.isActif());

                if (statement.executeUpdate() != 1) {
                    throw new SQLException("L'insertion du service n'a affecté aucune ligne.");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL n'a retourné aucun identifiant pour le service.");
                    }
                    long id = keys.getLong(1);
                    service.setId(id);
                    return id;
                }
            }
        });
    }

    @Override
    public void update(Service service) throws SQLException {
        if (service == null) {
            throw new IllegalArgumentException("Le service ne peut pas être null.");
        }

        withConnection(connection -> {
            String sql = """
                UPDATE service
                   SET nom = ?, description = ?, email = ?, telephone = ?, actif = ?
                 WHERE id_service = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, service.getNom());
                setNullableString(statement, 2, service.getDescription());
                setNullableString(statement, 3, service.getEmail());
                setNullableString(statement, 4, service.getTelephone());
                statement.setBoolean(5, service.isActif());
                statement.setLong(6, service.getId());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void updateActiveStatus(long serviceId, boolean actif) throws SQLException {
        withConnection(connection -> {
            String sql = "UPDATE service SET actif = ? WHERE id_service = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBoolean(1, actif);
                statement.setLong(2, serviceId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private static Service mapService(ResultSet rs) throws SQLException {
        Service service = new Service();
        service.setId(rs.getLong("id_service"));
        service.setNom(rs.getString("nom"));
        service.setDescription(rs.getString("description"));
        service.setEmail(rs.getString("email"));
        service.setTelephone(rs.getString("telephone"));
        service.setActif(rs.getBoolean("actif"));
        return service;
    }

    private static void setNullableString(
            PreparedStatement statement, int index, String value
    ) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
