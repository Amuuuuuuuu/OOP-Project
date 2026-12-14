import model.enums.Priorite;
import model.questionnaire.DefinitionQuestionnaire;
import model.signalement.ReponseQuestionnaire;
import service.QuestionnaireService;

import java.util.ArrayList;
import java.util.List;

public class QuestionnaireServiceTest {
    public static void main(String[] args) {
        QuestionnaireService service = new QuestionnaireService();
        DefinitionQuestionnaire definition = service.chargerDefinitionActive();
        assert definition.version().equals("1.0.0");
        assert definition.questions().size() == 6;

        List<ReponseQuestionnaire> answers = answers(definition,
                "MODERE", "UN_A_SEPT_JOURS", "UNE_RUE",
                "AUCUN_DANGER", "DE_SIX_A_VINGT", "AGGRAVATION_LENTE");
        assert service.validerReponses(answers, definition).isEmpty();
        assert service.calculerPrioriteSuggeree(answers, definition) == Priorite.MOYENNE;

        List<ReponseQuestionnaire> critical = answers(definition,
                "LIMITE", "MOINS_24H", "POINT_LOCALISE",
                "DANGER_IMMEDIAT", "DE_UN_A_CINQ", "STABLE_OU_AMELIORE");
        assert service.calculerPrioriteSuggeree(critical, definition) == Priorite.CRITIQUE;

        List<ReponseQuestionnaire> missing = new ArrayList<>(answers);
        missing.remove(0);
        assert !service.validerReponses(missing, definition).isEmpty();

        List<ReponseQuestionnaire> invalid = answers(definition,
                "INCONNU", "UN_A_SEPT_JOURS", "UNE_RUE",
                "AUCUN_DANGER", "DE_SIX_A_VINGT", "AGGRAVATION_LENTE");
        assert !service.validerReponses(invalid, definition).isEmpty();

        System.out.println("QuestionnaireServiceTest: OK");
    }

    private static List<ReponseQuestionnaire> answers(DefinitionQuestionnaire definition, String... values) {
        List<ReponseQuestionnaire> result = new ArrayList<>();
        for (int i = 0; i < definition.questions().size(); i++) {
            ReponseQuestionnaire answer = new ReponseQuestionnaire();
            answer.setCodeQuestion(definition.questions().get(i).code());
            answer.setValeurReponse(values[i]);
            answer.setVersionDefinition(definition.version());
            result.add(answer);
        }
        return result;
    }
}