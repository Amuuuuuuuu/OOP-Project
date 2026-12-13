package model.questionnaire;

import java.util.List;
import java.util.Objects;

/** Définition immuable d'une question du questionnaire CiviTrack. */
public record QuestionDefinition(String code, String intitule, boolean obligatoire, List<OptionReponse> options) {
    public QuestionDefinition {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Code de question obligatoire.");
        if (intitule == null || intitule.isBlank()) throw new IllegalArgumentException("Intitulé de question obligatoire.");
        options = List.copyOf(Objects.requireNonNull(options, "Les options sont obligatoires."));
        if (options.isEmpty()) throw new IllegalArgumentException("Une question doit proposer au moins une option.");
        long distinctCodes = options.stream().map(OptionReponse::code).distinct().count();
        if (distinctCodes != options.size()) throw new IllegalArgumentException("Les codes des options doivent être uniques.");
        code = code.trim();
        intitule = intitule.trim();
    }
}