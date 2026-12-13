package dao.jdbc;

import dao.interfaces.UtilisateurDAO;
import model.intervention.Service;
import model.utilisateur.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

/** Implémentation JDBC de la persistance des utilisateurs et de leurs sous-types. */
public class JdbcUtilisateurDAO extends JdbcDaoSupport implements UtilisateurDAO {

    public JdbcUtilisateurDAO() {
        super();
    }

    public JdbcUtilisateurDAO(Connection connection) {
        super(connection);
    }

    private static final String SELECT = """
        SELECT u.id_utilisateur, u.nom, u.prenom, u.email, u.telephone,
               u.mot_de_passe, u.date_creation, u.actif,
               c.adresse, c.points, c.rayon_notification,
               c.notifications_in_app, c.notifications_email, c.notifications_sms,
               e.matricule, e.fonction, e.date_recrutement, e.id_service, e.type_employe
          FROM utilisateur u
          LEFT JOIN citoyen c ON c.id_utilisateur = u.id_utilisateur
          LEFT JOIN employe e ON e.id_utilisateur = u.id_utilisateur
        """;

    private Utilisateur map(ResultSet rs) throws SQLException {
        // points est NOT NULL dans citoyen : il distingue correctement le sous-type
        // même lorsque l'adresse du citoyen est NULL ou vide.
        boolean citizen = rs.getObject("points") != null;
        String type = rs.getString("type_employe");
        Utilisateur utilisateur;

        if (citizen) {
            utilisateur = new Citoyen();
        } else if ("AGENT".equals(type)) {
            utilisateur = new Agent();
        } else if ("ADMINISTRATEUR".equals(type)) {
            utilisateur = new Administrateur();
        } else {
            throw new SQLException(
                    "Sous-type utilisateur inconnu pour id " + rs.getLong("id_utilisateur")
            );
        }

        utilisateur.setId(rs.getLong("id_utilisateur"));
        utilisateur.setNom(rs.getString("nom"));
        utilisateur.setPrenom(rs.getString("prenom"));
        utilisateur.setEmail(rs.getString("email"));
        utilisateur.setTelephone(rs.getString("telephone"));
        utilisateur.setMotDePasseHash(rs.getString("mot_de_passe"));

        LocalDateTime dateCreation = rs.getObject("date_creation", LocalDateTime.class);
        if (dateCreation != null) {
            utilisateur.setDateCreation(dateCreation);
        }
        utilisateur.setActif(rs.getBoolean("actif"));

        if (utilisateur instanceof Citoyen citoyen) {
            citoyen.setAdresse(rs.getString("adresse"));
            citoyen.setPoints(rs.getInt("points"));
            citoyen.setRayonNotification(rs.getBigDecimal("rayon_notification"));
            citoyen.setNotificationsInApp(rs.getBoolean("notifications_in_app"));
            citoyen.setNotificationsEmail(rs.getBoolean("notifications_email"));
            citoyen.setNotificationsSMS(rs.getBoolean("notifications_sms"));
        } else {
            Employe employe = (Employe) utilisateur;
            employe.setMatricule(rs.getString("matricule"));
            employe.setFonction(rs.getString("fonction"));

            Date dateRecrutement = rs.getDate("date_recrutement");
            if (dateRecrutement == null) {
                throw new SQLException(
                        "Date de recrutement absente pour l'employé "
                                + rs.getLong("id_utilisateur")
                );
            }
            employe.setDateRecrutement(dateRecrutement.toLocalDate());

            long serviceId = rs.getLong("id_service");
            if (!rs.wasNull()) {
                Service service = new Service();
                service.setId(serviceId);
                employe.setService(service);
            }
        }

        return utilisateur;
    }

    @Override
    public Optional<Utilisateur> findById(long id) throws SQLException {
        return one("WHERE u.id_utilisateur = ?", id);
    }

    @Override
    public Optional<Utilisateur> findByEmail(String email) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SELECT + " WHERE u.email = ?")) {
                statement.setString(1, email);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    private Optional<Utilisateur> one(String where, long id) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SELECT + " " + where)) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public long insertCitoyen(Citoyen citoyen) throws SQLException {
        if (citoyen == null
                || citoyen.getMotDePasseHash() == null
                || citoyen.getRayonNotification() == null) {
            throw new IllegalArgumentException("Données citoyen incomplètes.");
        }

        return withConnection(connection -> {
            boolean ownsTransaction = connection.getAutoCommit();
            Savepoint savepoint = null;

            if (ownsTransaction) {
                connection.setAutoCommit(false);
            } else {
                savepoint = connection.setSavepoint();
            }

            try {
                long id;

                String insertUtilisateur = """
                    INSERT INTO utilisateur (
                        nom, prenom, email, telephone, mot_de_passe, date_creation, actif
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;

                try (PreparedStatement statement = connection.prepareStatement(
                        insertUtilisateur, Statement.RETURN_GENERATED_KEYS
                )) {
                    statement.setString(1, citoyen.getNom());
                    statement.setString(2, citoyen.getPrenom());
                    statement.setString(3, citoyen.getEmail());
                    statement.setString(4, citoyen.getTelephone());
                    statement.setString(5, citoyen.getMotDePasseHash());
                    statement.setObject(6, citoyen.getDateCreation());
                    statement.setBoolean(7, citoyen.isActif());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("La création de l'utilisateur a échoué.");
                    }

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("ID utilisateur absent.");
                        }
                        id = keys.getLong(1);
                    }
                }

                String insertCitoyen = """
                    INSERT INTO citoyen (
                        id_utilisateur, adresse, points, rayon_notification,
                        notifications_in_app, notifications_email, notifications_sms
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;

                try (PreparedStatement statement = connection.prepareStatement(insertCitoyen)) {
                    statement.setLong(1, id);
                    statement.setString(2, citoyen.getAdresse());
                    statement.setInt(3, citoyen.getPoints());
                    statement.setBigDecimal(4, citoyen.getRayonNotification());
                    statement.setBoolean(5, citoyen.isNotificationsInApp());
                    statement.setBoolean(6, citoyen.isNotificationsEmail());
                    statement.setBoolean(7, citoyen.isNotificationsSMS());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("La création du profil citoyen a échoué.");
                    }
                }

                if (ownsTransaction) {
                    connection.commit();
                } else {
                    connection.releaseSavepoint(savepoint);
                }

                citoyen.setId(id);
                return id;
            } catch (SQLException | RuntimeException | Error exception) {
                try {
                    if (ownsTransaction) {
                        connection.rollback();
                    } else {
                        connection.rollback(savepoint);
                    }
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
            // Ne pas réactiver auto-commit ici : setAutoCommit(true) peut valider
            // une transaction si le rollback a échoué. En mode autonome, la connexion
            // sera fermée par JdbcDaoSupport après le retour de cette opération.
        });
    }

    @Override
    public long createEmploye(Employe employe) throws SQLException {
        if (hasSharedConnection()) {
            throw new SQLException(
                    "creer_employe gère sa propre transaction et ne peut pas être imbriquée."
            );
        }
        if (employe == null
                || employe.getMotDePasseHash() == null
                || employe.getDateRecrutement() == null
                || employe.getMatricule() == null
                || employe.getFonction() == null) {
            throw new IllegalArgumentException("Données employé incomplètes.");
        }

        String type;
        if (employe instanceof Agent) {
            type = "AGENT";
        } else if (employe instanceof Administrateur) {
            type = "ADMINISTRATEUR";
        } else {
            throw new IllegalArgumentException("Sous-type employé non pris en charge.");
        }

        if (employe instanceof Agent && employe.getService() == null) {
            throw new IllegalArgumentException("Un agent doit être rattaché à un service.");
        }

        try (Connection connection = config.DatabaseConnection.getConnection();
             CallableStatement statement =
                     connection.prepareCall("{CALL creer_employe(?,?,?,?,?,?,?,?,?,?)}")) {

            statement.setString(1, employe.getNom());
            statement.setString(2, employe.getPrenom());
            statement.setString(3, employe.getEmail());
            statement.setString(4, employe.getTelephone());
            statement.setString(5, employe.getMotDePasseHash());
            statement.setString(6, employe.getMatricule());
            statement.setString(7, employe.getFonction());
            statement.setDate(8, Date.valueOf(employe.getDateRecrutement()));

            if (employe.getService() == null) {
                statement.setNull(9, Types.BIGINT);
            } else {
                statement.setLong(9, employe.getService().getId());
            }
            statement.setString(10, type);

            boolean hasResultSet = statement.execute();
            while (true) {
                if (hasResultSet) {
                    try (ResultSet rs = statement.getResultSet()) {
                        if (rs.next()) {
                            long id = rs.getLong("id_utilisateur_cree");
                            employe.setId(id);
                            return id;
                        }
                    }
                } else if (statement.getUpdateCount() == -1) {
                    break;
                }
                hasResultSet = statement.getMoreResults();
            }

            throw new SQLException("La procédure n'a retourné aucun identifiant.");
        }
    }

    @Override
    public void updateProfile(Utilisateur utilisateur) throws SQLException {
        if (utilisateur == null) {
            throw new IllegalArgumentException("Utilisateur null.");
        }

        withConnection(connection -> {
            String sql = """
                UPDATE utilisateur
                   SET nom = ?, prenom = ?, email = ?, telephone = ?
                 WHERE id_utilisateur = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, utilisateur.getNom());
                statement.setString(2, utilisateur.getPrenom());
                statement.setString(3, utilisateur.getEmail());
                statement.setString(4, utilisateur.getTelephone());
                statement.setLong(5, utilisateur.getId());
                if (statement.executeUpdate() == 0) {
                    ensureUserExists(connection, utilisateur.getId());
                }
            }
            return null;
        });
    }

    @Override
    public void updatePasswordHash(long utilisateurId, String passwordHash) throws SQLException {
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Hash obligatoire.");
        }

        withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE utilisateur SET mot_de_passe = ? WHERE id_utilisateur = ?"
            )) {
                statement.setString(1, passwordHash);
                statement.setLong(2, utilisateurId);
                if (statement.executeUpdate() == 0) {
                    ensureUserExists(connection, utilisateurId);
                }
            }
            return null;
        });
    }

    @Override
    public void updateActiveStatus(long utilisateurId, boolean actif) throws SQLException {
        withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE utilisateur SET actif = ? WHERE id_utilisateur = ?"
            )) {
                statement.setBoolean(1, actif);
                statement.setLong(2, utilisateurId);
                if (statement.executeUpdate() == 0) {
                    ensureUserExists(connection, utilisateurId);
                }
            }
            return null;
        });
    }

    /**
     * MySQL peut retourner 0 lorsqu'un UPDATE retrouve la ligne mais que
     * les valeurs sont déjà identiques. Vérifier l'existence séparément évite
     * de signaler à tort un utilisateur introuvable.
     */
    private static void ensureUserExists(Connection connection, long utilisateurId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM utilisateur WHERE id_utilisateur = ?")) {
            statement.setLong(1, utilisateurId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Utilisateur introuvable : " + utilisateurId);
                }
            }
        }
    }
}
