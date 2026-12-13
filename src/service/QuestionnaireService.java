package service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.enums.Priorite;
import model.questionnaire.DefinitionQuestionnaire;
import model.questionnaire.OptionReponse;
import model.questionnaire.QuestionDefinition;
import model.signalement.ReponseQuestionnaire;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Charge, valide et évalue les réponses selon une définition versionnée du questionnaire. */
public class QuestionnaireService {
    private static final String ACTIVE_RESOURCE = "questionnaire/definition-active.json";
    private final ObjectMapper mapper;

    public QuestionnaireService() {
        this(new ObjectMapper());
    }

    QuestionnaireService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public DefinitionQuestionnaire chargerDefinitionActive() {
        try (InputStream activeStream = resource(ACTIVE_RESOURCE)) {
            JsonNode active = mapper.readTree(activeStream);
            String version = requiredText(active, "version");
            String resourcePath = requiredText(active, "resource");
            if (!resourcePath.startsWith("questionnaire/versions/")
                    || resourcePath.contains("..") || !resourcePath.endsWith(".json")) {
                throw new IllegalStateException("Chemin de définition du questionnaire invalide.");
            }
            try (InputStream versionStream = resource(resourcePath)) {
                JsonNode root = mapper.readTree(versionStream);
                if (!version.equals(requiredText(root, "version"))) {
                    throw new IllegalStateException("La version active ne correspond pas au fichier de définition.");
                }
                return toDefinition(root);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de charger la définition active du questionnaire.", exception);
        }
    }

    public List<String> validerReponses(List<ReponseQuestionnaire> reponses,
                                        DefinitionQuestionnaire definition) {
        if (definition == null) throw new IllegalArgumentException("La définition du questionnaire est obligatoire.");
        List<String> erreurs = new ArrayList<>();
        if (reponses == null) {
            erreurs.add("Les réponses au questionnaire sont obligatoires.");
            return erreurs;
        }

        Set<String> codesRecus = new HashSet<>();
        for (ReponseQuestionnaire reponse : reponses) {
            if (reponse == null) {
                erreurs.add("Une réponse est vide.");
                continue;
            }
            String versionReponse = reponse.getVersionDefinition();
            if (versionReponse == null || versionReponse.isBlank()) {
                erreurs.add("Version du questionnaire manquante pour la réponse " + reponse.getCodeQuestion() + ".");
            } else if (!definition.version().equals(versionReponse)) {
                erreurs.add("Version du questionnaire incohérente pour la réponse " + reponse.getCodeQuestion() + ".");
            }
            String code = reponse.getCodeQuestion();
            String valeur = reponse.getValeurReponse();
            if (code == null || code.isBlank()) {
                erreurs.add("Une réponse ne possède pas de code de question.");
                continue;
            }
            QuestionDefinition question = trouverQuestion(definition, code);
            if (question == null) {
                erreurs.add("Question inconnue : " + code + ".");
                continue;
            }
            if (!codesRecus.add(code)) {
                erreurs.add("La question " + code + " possède plusieurs réponses.");
            }
            if (valeur == null || valeur.isBlank()
                    || question.options().stream().noneMatch(option -> option.code().equals(valeur))) {
                erreurs.add("Valeur invalide pour la question " + code + ".");
            }
        }

        for (QuestionDefinition question : definition.questions()) {
            if (question.obligatoire() && !codesRecus.contains(question.code())) {
                erreurs.add("Réponse obligatoire manquante : " + question.code() + ".");
            }
        }
        return List.copyOf(erreurs);
    }

    public Priorite calculerPrioriteSuggeree(List<ReponseQuestionnaire> reponses,
                                              DefinitionQuestionnaire definition) {
        List<String> erreurs = validerReponses(reponses, definition);
        if (!erreurs.isEmpty()) {
            throw new IllegalArgumentException("Questionnaire invalide : " + String.join(" ", erreurs));
        }

        int scoreTotal = 0;
        boolean dangerImmediat = false;
        for (ReponseQuestionnaire reponse : reponses) {
            QuestionDefinition question = trouverQuestion(definition, reponse.getCodeQuestion());
            OptionReponse option = question.options().stream()
                    .filter(candidate -> candidate.code().equals(reponse.getValeurReponse()))
                    .findFirst().orElseThrow();
            scoreTotal += option.score();
            dangerImmediat |= option.prioriteCritique();
        }

        if (dangerImmediat) return definition.dangerImmediatPriorite();
        if (scoreTotal <= definition.seuilFaibleMaximum()) return Priorite.FAIBLE;
        if (scoreTotal <= definition.seuilMoyenneMaximum()) return Priorite.MOYENNE;
        if (scoreTotal <= definition.seuilEleveeMaximum()) return Priorite.ELEVEE;
        return Priorite.CRITIQUE;
    }

    private DefinitionQuestionnaire toDefinition(JsonNode root) {
        List<QuestionDefinition> questions = new ArrayList<>();
        JsonNode questionNodes = root.path("questions");
        if (!questionNodes.isArray()) throw new IllegalStateException("La liste des questions est invalide.");

        for (JsonNode questionNode : questionNodes) {
            List<OptionReponse> options = new ArrayList<>();
            JsonNode optionNodes = questionNode.path("options");
            if (!optionNodes.isArray()) throw new IllegalStateException("Les options d'une question sont invalides.");
            for (JsonNode optionNode : optionNodes) {
                options.add(new OptionReponse(
                        requiredText(optionNode, "code"),
                        requiredText(optionNode, "libelle"),
                        requiredInt(optionNode, "score"),
                        optionNode.path("prioriteCritique").asBoolean(false)));
            }
            questions.add(new QuestionDefinition(
                    requiredText(questionNode, "code"),
                    requiredText(questionNode, "intitule"),
                    questionNode.path("obligatoire").asBoolean(false),
                    options));
        }

        JsonNode priorities = root.path("priorites");
        return new DefinitionQuestionnaire(
                requiredText(root, "version"),
                requiredText(root, "titre"),
                questions,
                requiredInt(priorities, "seuilFaibleMaximum"),
                requiredInt(priorities, "seuilMoyenneMaximum"),
                requiredInt(priorities, "seuilEleveeMaximum"),
                Priorite.valueOf(requiredText(priorities, "dangerImmediatPriorite")));
    }

    private static QuestionDefinition trouverQuestion(DefinitionQuestionnaire definition, String code) {
        return definition.questions().stream()
                .filter(question -> question.code().equals(code))
                .findFirst().orElse(null);
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IllegalStateException("Champ JSON obligatoire ou invalide : " + field);
        }
        return value.asText().trim();
    }

    private static int requiredInt(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.canConvertToInt()) throw new IllegalStateException("Champ numérique invalide : " + field);
        return value.asInt();
    }

    private static InputStream resource(String path) {
        InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Ressource introuvable : " + path);
        return stream;
    }
}