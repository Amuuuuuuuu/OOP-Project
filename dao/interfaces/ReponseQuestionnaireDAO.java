package dao.interfaces;

import model.signalement.ReponseQuestionnaire;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Persistance des réponses au questionnaire associées à un signalement. */
public interface ReponseQuestionnaireDAO {

    Optional<ReponseQuestionnaire> findById(long reponseId) throws SQLException;

    List<ReponseQuestionnaire> findBySignalementId(long signalementId) throws SQLException;

    Optional<ReponseQuestionnaire> findBySignalementIdAndCodeQuestion(
            long signalementId, String codeQuestion) throws SQLException;

    /**
     * Insère une réponse. Une seule réponse par code_question et signalement
     * est autorisée par uq_reponse_signalement_question.
     */
    long insert(ReponseQuestionnaire reponse) throws SQLException;

    /** Met à jour la valeur de réponse, sans déplacer la réponse vers un autre signalement. */
    void updateValue(long reponseId, String valeurReponse) throws SQLException;

    void delete(long reponseId) throws SQLException;
}
