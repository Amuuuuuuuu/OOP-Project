package model.questionnaire;

import model.enums.Priorite;
import java.util.List;
import java.util.Objects;

/** Version immuable du questionnaire utilisée pour qualifier un signalement. */
public record DefinitionQuestionnaire(
        String version, String titre, List<QuestionDefinition> questions,
        int seuilFaibleMaximum, int seuilMoyenneMaximum, int seuilEleveeMaximum,
        Priorite dangerImmediatPriorite) {
    public DefinitionQuestionnaire {
        if (version == null || version.isBlank()) throw new IllegalArgumentException("Version obligatoire.");
        if (titre == null || titre.isBlank()) throw new IllegalArgumentException("Titre obligatoire.");
        questions = List.copyOf(Objects.requireNonNull(questions, "Questions obligatoires."));
        if (questions.isEmpty()) throw new IllegalArgumentException("Le questionnaire doit contenir des questions.");
        if (seuilFaibleMaximum < 0 || seuilMoyenneMaximum <= seuilFaibleMaximum
                || seuilEleveeMaximum <= seuilMoyenneMaximum)
            throw new IllegalArgumentException("Les seuils de priorité doivent être strictement croissants.");
        if (dangerImmediatPriorite == null) throw new IllegalArgumentException("Priorité de danger obligatoire.");
        long distinctCodes = questions.stream().map(QuestionDefinition::code).distinct().count();
        if (distinctCodes != questions.size()) throw new IllegalArgumentException("Les codes de questions doivent être uniques.");
        version = version.trim();
        titre = titre.trim();
    }
}