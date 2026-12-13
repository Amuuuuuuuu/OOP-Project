package dao.jdbc;

import dao.interfaces.EmployeDAO;
import model.intervention.Service;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Employe;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation JDBC des données communes utilisateur et des attributs employé.
 */
public class JdbcEmployeDAO extends JdbcDaoSupport implements EmployeDAO {

    private static final String SELECT = """
        SELECT u.id_utilisateur, u.nom, u.prenom, u.email, u.telephone,
               u.mot_de_passe, u.date_creation, u.actif,
               e.matricule, e.fonction, e.date_recrutement,
               e.id_service, e.type_employe
          FROM employe e
          JOIN utilisateur u ON u.id_utilisateur = e.id_utilisateur
        """;

    public JdbcEmployeDAO() {
        super();
    }

    public JdbcEmployeDAO(Connection connection) {
        super(connection);
    }

    private Employe map(ResultSet rs) throws SQLException {
        String type = rs.getString("type_employe");
        Employe employe;

        if ("AGENT".equals(type)) {
            employe = new Agent();
        } else if ("ADMINISTRATEUR".equals(type)) {
            employe = new Administrateur();
        } else {
            throw new SQLException("Type d'employé inconnu : " + type);
        }

        employe.setId(rs.getLong("id_utilisateur"));
        employe.setNom(rs.getString("nom"));
        employe.setPrenom(rs.getString("prenom"));
        employe.setEmail(rs.getString("email"));
        employe.setTelephone(rs.getString("telephone"));
        employe.setMotDePasseHash(rs.getString("mot_de_passe"));

        java.time.LocalDateTime dateCreation = rs.getObject("date_creation", java.time.LocalDateTime.class);
        if (dateCreation != null) {
            employe.setDateCreation(dateCreation);
        }
        employe.setActif(rs.getBoolean("actif"));

        employe.setMatricule(rs.getString("matricule"));
        employe.setFonction(rs.getString("fonction"));
        employe.setDateRecrutement(rs.getDate("date_recrutement").toLocalDate());

        long serviceId = rs.getLong("id_service");
        if (!rs.wasNull()) {
            Service service = new Service();
            service.setId(serviceId);
            employe.setService(service);
        }

        return employe;
    }

    @Override
    public Optional<Employe> findById(long id) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SELECT + " WHERE e.id_utilisateur = ?")) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Employe> findByServiceId(long id) throws SQLException {
        return withConnection(connection -> {
            List<Employe> employes = new ArrayList<>();
            String sql = SELECT + " WHERE e.id_service = ? ORDER BY e.matricule";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        employes.add(map(rs));
                    }
                }
            }
            return employes;
        });
    }

    @Override
    public void updateDetails(Employe employe) throws SQLException {
        if (employe == null || employe.getDateRecrutement() == null
                || employe.getMatricule() == null || employe.getFonction() == null) {
            throw new IllegalArgumentException("Informations employé obligatoires.");
        }
        if (employe instanceof Agent && employe.getService() == null) {
            throw new IllegalArgumentException("Un agent doit avoir un service.");
        }

        withConnection(connection -> {
            String sql = """
                UPDATE employe
                   SET matricule = ?, fonction = ?, date_recrutement = ?, id_service = ?
                 WHERE id_utilisateur = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, employe.getMatricule());
                statement.setString(2, employe.getFonction());
                statement.setDate(3, java.sql.Date.valueOf(employe.getDateRecrutement()));
                if (employe.getService() == null) {
                    statement.setNull(4, Types.BIGINT);
                } else {
                    statement.setLong(4, employe.getService().getId());
                }
                statement.setLong(5, employe.getId());

                if (statement.executeUpdate() == 0) {
                    ensureEmployeeExists(connection, employe.getId());
                }
            }
            return null;
        });
    }
    /**
     * Un UPDATE sans changement peut retourner 0 ligne modifiée sous MySQL.
     */
    private static void ensureEmployeeExists(Connection connection, long employeId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM employe WHERE id_utilisateur = ?")) {
            statement.setLong(1, employeId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Employé introuvable : " + employeId);
                }
            }
        }
    }

}
