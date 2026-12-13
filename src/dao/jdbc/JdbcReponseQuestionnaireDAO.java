package dao.jdbc;

import dao.interfaces.ReponseQuestionnaireDAO;
import model.signalement.ReponseQuestionnaire;
import model.signalement.Signalement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC de reponse_questionnaire. */
public class JdbcReponseQuestionnaireDAO extends JdbcDaoSupport implements ReponseQuestionnaireDAO {

    public JdbcReponseQuestionnaireDAO() {
        super();
    }

    public JdbcReponseQuestionnaireDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<ReponseQuestionnaire> findById(long reponseId) throws SQLException {
        return withConnection(connection -> {
            String sql = selectSql() + " WHERE rq.id_reponse = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, reponseId);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapResponse(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<ReponseQuestionnaire> findBySignalementId(long signalementId) throws SQLException {
        return withConnection(connection -> {
            String sql = selectSql() + """
                 WHERE rq.id_signalement = ?
                 ORDER BY rq.date_reponse, rq.id_reponse
                """;
            List<ReponseQuestionnaire> responses = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, signalementId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        responses.add(mapResponse(rs));
                    }
                }
            }
            return responses;
        });
    }

    @Override
    public Optional<ReponseQuestionnaire> findBySignalementIdAndCodeQuestion(
            long signalementId, String codeQuestion
    ) throws SQLException {
        if (codeQuestion == null || codeQuestion.trim().isEmpty()) {
            throw new IllegalArgumentException("Le code de question est obligatoire.");
        }
        return withConnection(connection -> {
            String sql = selectSql() + """
                 WHERE rq.id_signalement = ? AND rq.code_question = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, signalementId);
                statement.setString(2, codeQuestion);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapResponse(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public long insert(ReponseQuestionnaire reponse) throws SQLException {
        if (reponse == null || reponse.getSignalement() == null
                || reponse.getCodeQuestion() == null || reponse.getCodeQuestion().trim().isEmpty()
                || reponse.getValeurReponse() == null || reponse.getVersionDefinition() == null) {
            throw new IllegalArgumentException(
                    "La réponse, son signalement, son code et sa valeur sont obligatoires.");
        }
        return withConnection(connection -> {
            String sql = """
                INSERT INTO reponse_questionnaire
                    (id_signalement, version_definition, code_question, valeur_reponse, date_reponse)
                VALUES (?, ?, ?, ?, ?)
                """;
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, reponse.getSignalement().getId());
                statement.setString(2, reponse.getVersionDefinition());
                statement.setString(3, reponse.getCodeQuestion());
                statement.setString(4, reponse.getValeurReponse());
                statement.setObject(5, reponse.getDateReponse());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("L'insertion de la réponse au questionnaire a échoué.");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL n'a retourné aucun identifiant de réponse.");
                    }
                    long id = keys.getLong(1);
                    reponse.setIdReponse(id);
                    return id;
                }
            }
        });
    }

    @Override
    public void updateValue(long reponseId, String valeurReponse) throws SQLException {
        if (valeurReponse == null) {
            throw new IllegalArgumentException("La valeur de réponse ne peut pas être null.");
        }
        withConnection(connection -> {
            String sql = "UPDATE reponse_questionnaire SET valeur_reponse = ? WHERE id_reponse = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, valeurReponse);
                statement.setLong(2, reponseId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void delete(long reponseId) throws SQLException {
        withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement("DELETE FROM reponse_questionnaire WHERE id_reponse = ?")) {
                statement.setLong(1, reponseId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private static String selectSql() {
        return """
            SELECT rq.id_reponse, rq.id_signalement, rq.code_question,
                   rq.valeur_reponse, rq.version_definition, rq.date_reponse
              FROM reponse_questionnaire rq
            """;
    }

    private static ReponseQuestionnaire mapResponse(ResultSet rs) throws SQLException {
        ReponseQuestionnaire response = new ReponseQuestionnaire();
        response.setIdReponse(rs.getLong("id_reponse"));
        response.setCodeQuestion(rs.getString("code_question"));
        response.setValeurReponse(rs.getString("valeur_reponse"));
        response.setVersionDefinition(rs.getString("version_definition"));
        response.setDateReponse(rs.getObject("date_reponse", java.time.LocalDateTime.class));

        Signalement signalement = new Signalement();
        signalement.setId(rs.getLong("id_signalement"));
        response.setSignalement(signalement);
        return response;
    }
}
