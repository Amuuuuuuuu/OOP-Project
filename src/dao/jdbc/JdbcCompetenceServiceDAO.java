package dao.jdbc;

import dao.interfaces.CompetenceServiceDAO;
import model.enums.TypeProbleme;
import model.intervention.CompetenceService;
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

/** Implémentation JDBC de la table competence_service. */
public class JdbcCompetenceServiceDAO extends JdbcDaoSupport implements CompetenceServiceDAO {

    public JdbcCompetenceServiceDAO() {
        super();
    }

    public JdbcCompetenceServiceDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<CompetenceService> findById(long competenceId) throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT cs.id_competence, cs.id_service, cs.type_probleme,
                       cs.description, s.nom AS service_nom
                  FROM competence_service cs
                  JOIN service s ON s.id_service = cs.id_service
                 WHERE cs.id_competence = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, competenceId);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapCompetence(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<CompetenceService> findByServiceId(long serviceId) throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT cs.id_competence, cs.id_service, cs.type_probleme,
                       cs.description, s.nom AS service_nom
                  FROM competence_service cs
                  JOIN service s ON s.id_service = cs.id_service
                 WHERE cs.id_service = ?
                 ORDER BY cs.type_probleme, cs.id_competence
                """;
            List<CompetenceService> result = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, serviceId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapCompetence(rs));
                    }
                }
            }
            return result;
        });
    }

    @Override
    public Optional<CompetenceService> findByServiceIdAndTypeProbleme(
            long serviceId, TypeProbleme typeProbleme
    ) throws SQLException {
        if (typeProbleme == null) {
            throw new IllegalArgumentException("Le type de problème ne peut pas être null.");
        }

        return withConnection(connection -> {
            String sql = """
                SELECT cs.id_competence, cs.id_service, cs.type_probleme,
                       cs.description, s.nom AS service_nom
                  FROM competence_service cs
                  JOIN service s ON s.id_service = cs.id_service
                 WHERE cs.id_service = ? AND cs.type_probleme = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, serviceId);
                statement.setString(2, typeProbleme.name());
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapCompetence(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public long insert(CompetenceService competence) throws SQLException {
        if (competence == null || competence.getService() == null
                || competence.getTypeProbleme() == null) {
            throw new IllegalArgumentException(
                    "La compétence, son service et son type de problème sont obligatoires.");
        }

        return withConnection(connection -> {
            String sql = """
                INSERT INTO competence_service (id_service, type_probleme, description)
                VALUES (?, ?, ?)
                """;
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, competence.getService().getId());
                statement.setString(2, competence.getTypeProbleme().name());
                if (competence.getDescription() == null) {
                    statement.setNull(3, Types.VARCHAR);
                } else {
                    statement.setString(3, competence.getDescription());
                }
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("L'insertion de la compétence a échoué.");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL n'a retourné aucun identifiant de compétence.");
                    }
                    long id = keys.getLong(1);
                    competence.setId(id);
                    return id;
                }
            }
        });
    }

    @Override
    public void updateDescription(long competenceId, String description) throws SQLException {
        withConnection(connection -> {
            String sql = "UPDATE competence_service SET description = ? WHERE id_competence = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (description == null) {
                    statement.setNull(1, Types.VARCHAR);
                } else {
                    statement.setString(1, description);
                }
                statement.setLong(2, competenceId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void delete(long competenceId) throws SQLException {
        withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement("DELETE FROM competence_service WHERE id_competence = ?")) {
                statement.setLong(1, competenceId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private static CompetenceService mapCompetence(ResultSet rs) throws SQLException {
        CompetenceService competence = new CompetenceService();
        competence.setId(rs.getLong("id_competence"));
        competence.setTypeProbleme(TypeProbleme.valueOf(rs.getString("type_probleme")));
        competence.setDescription(rs.getString("description"));

        Service service = new Service();
        service.setId(rs.getLong("id_service"));
        service.setNom(rs.getString("service_nom"));
        competence.setService(service);
        return competence;
    }
}
