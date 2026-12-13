package dao.jdbc;

import dao.interfaces.CitoyenDAO;
import model.utilisateur.Citoyen;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Optional;

/** Implémentation JDBC du contrat CitoyenDAO. */
public class JdbcCitoyenDAO extends JdbcDaoSupport implements CitoyenDAO {

    private static final String SELECT_BY_ID = """
        SELECT u.id_utilisateur, u.nom, u.prenom, u.email, u.telephone,
               u.mot_de_passe, u.date_creation, u.actif,
               c.adresse, c.points, c.rayon_notification,
               c.notifications_in_app, c.notifications_email, c.notifications_sms
          FROM utilisateur u
          JOIN citoyen c ON c.id_utilisateur = u.id_utilisateur
         WHERE c.id_utilisateur = ?
        """;

    public JdbcCitoyenDAO() {
        super();
    }

    /** Utiliser ce constructeur lorsqu'un Service partage une transaction JDBC. */
    public JdbcCitoyenDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<Citoyen> findById(long citoyenId) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
                statement.setLong(1, citoyenId);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }

                    Citoyen citoyen = new Citoyen();
                    citoyen.setId(rs.getLong("id_utilisateur"));
                    citoyen.setNom(rs.getString("nom"));
                    citoyen.setPrenom(rs.getString("prenom"));
                    citoyen.setEmail(rs.getString("email"));
                    citoyen.setTelephone(rs.getString("telephone"));
                    citoyen.setMotDePasseHash(rs.getString("mot_de_passe"));
                    citoyen.setDateCreation(rs.getObject("date_creation", java.time.LocalDateTime.class));
                    citoyen.setActif(rs.getBoolean("actif"));

                    citoyen.setAdresse(rs.getString("adresse"));
                    citoyen.setPoints(rs.getInt("points"));
                    BigDecimal rayon = rs.getBigDecimal("rayon_notification");
                    citoyen.setRayonNotification(rayon);
                    citoyen.setNotificationsInApp(rs.getBoolean("notifications_in_app"));
                    citoyen.setNotificationsEmail(rs.getBoolean("notifications_email"));
                    citoyen.setNotificationsSMS(rs.getBoolean("notifications_sms"));
                    return Optional.of(citoyen);
                }
            }
        });
    }

    @Override
    public void updateProfile(Citoyen citoyen) throws SQLException {
        if (citoyen == null) {
            throw new IllegalArgumentException("Le citoyen ne peut pas être null.");
        }

        withConnection(connection -> {
            String sql = """
                UPDATE citoyen
                   SET adresse = ?, rayon_notification = ?
                 WHERE id_utilisateur = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (citoyen.getAdresse() == null) {
                    statement.setNull(1, Types.VARCHAR);
                } else {
                    statement.setString(1, citoyen.getAdresse());
                }
                statement.setBigDecimal(2, citoyen.getRayonNotification());
                statement.setLong(3, citoyen.getId());
                if (statement.executeUpdate() == 0) {
                    ensureCitizenExists(connection, citoyen.getId());
                }
            }
            return null;
        });
    }

    @Override
    public void updateNotificationPreferences(
            long citoyenId, boolean inApp, boolean email, boolean sms
    ) throws SQLException {
        withConnection(connection -> {
            String sql = """
                UPDATE citoyen
                   SET notifications_in_app = ?,
                       notifications_email = ?,
                       notifications_sms = ?
                 WHERE id_utilisateur = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBoolean(1, inApp);
                statement.setBoolean(2, email);
                statement.setBoolean(3, sms);
                statement.setLong(4, citoyenId);
                if (statement.executeUpdate() == 0) {
                    ensureCitizenExists(connection, citoyenId);
                }
            }
            return null;
        });
    }

    @Override
    public void setPoints(long citoyenId, int nouveauSolde) throws SQLException {
        if (nouveauSolde < 0) {
            throw new IllegalArgumentException("Le solde de points ne peut pas être négatif.");
        }

        withConnection(connection -> {
            String sql = "UPDATE citoyen SET points = ? WHERE id_utilisateur = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, nouveauSolde);
                statement.setLong(2, citoyenId);
                if (statement.executeUpdate() == 0) {
                    ensureCitizenExists(connection, citoyenId);
                }
            }
            return null;
        });
    }

    /**
     * Un UPDATE inchangé peut affecter 0 ligne selon la configuration MySQL.
     * Vérifier l'existence séparément évite un faux diagnostic.
     */
    private static void ensureCitizenExists(Connection connection, long citoyenId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM citoyen WHERE id_utilisateur = ?")) {
            statement.setLong(1, citoyenId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Citoyen introuvable: " + citoyenId);
                }
            }
        }
    }
}
