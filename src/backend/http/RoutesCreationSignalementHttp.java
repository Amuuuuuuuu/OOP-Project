package backend.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import model.enums.TypeProbleme;
import model.signalement.ReponseQuestionnaire;
import service.CreationSignalementService;
import service.DemandeCreationSignalement;
import service.ResultatCreationSignalement;
import service.QuestionnaireService;
import model.questionnaire.DefinitionQuestionnaire;
import model.questionnaire.QuestionDefinition;
import service.authentification.BackendAuthentification;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** Route publique/authentifiée de création d'un signalement via le Service métier. */
final class RoutesCreationSignalementHttp {
    private static final String CHEMIN = "/api/signalements/creation";
    private static final int TAILLE_MAX_CORPS = 16 * 1024;

    private final BackendAuthentification authentification;
    private final CreationSignalementService creation;
    private final QuestionnaireService questionnaire;
    private final ObjectMapper json = new ObjectMapper();

    RoutesCreationSignalementHttp(
            BackendAuthentification authentification,
            CreationSignalementService creation,
            QuestionnaireService questionnaire) {
        if (authentification == null || creation == null || questionnaire == null) {
            throw new IllegalArgumentException("Authentification et Services de création/questionnaire obligatoires.");
        }
        this.authentification = authentification;
        this.creation = creation;
        this.questionnaire = questionnaire;
    }

    void enregistrer(HttpServer serveur) {
        serveur.createContext(CHEMIN, this::creer);
        serveur.createContext("/api/questionnaire/definition-active", this::definitionActive);
    }

    private void definitionActive(HttpExchange echange) throws IOException {
        try (echange) {
            if (!"/api/questionnaire/definition-active".equals(echange.getRequestURI().getPath())) {
                erreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"GET".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "GET");
                erreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            try {
                DefinitionQuestionnaire definition = questionnaire.chargerDefinitionActive();
                List<QuestionHttp> questions = definition.questions().stream()
                        .map(q -> new QuestionHttp(q.code(), q.intitule(), q.obligatoire(),
                                q.options().stream().map(o -> new OptionHttp(o.code(), o.libelle())).toList()))
                        .toList();
                repondre(echange, 200, new DefinitionHttp(definition.version(), definition.titre(), questions));
            } catch (IllegalStateException indisponible) {
                erreur(echange, 503, "Questionnaire temporairement indisponible.");
            }
        }
    }

    private void creer(HttpExchange echange) throws IOException {
        try (echange) {
            if (!CHEMIN.equals(echange.getRequestURI().getPath())) {
                erreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"POST".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "POST");
                erreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            String contentType = echange.getRequestHeaders().getFirst("Content-Type");
            if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT)
                    .split(";", 2)[0].trim().equals("application/json")) {
                erreur(echange, 415, "Content-Type application/json obligatoire.");
                return;
            }

            String jeton = bearer(echange);
            boolean jetonPresente = echange.getRequestHeaders().getFirst("Authorization") != null;
            if (jetonPresente && jeton == null) {
                erreur(echange, 401, "En-tête Authorization invalide.");
                return;
            }
            if (jeton != null) {
                try {
                    authentification.requetesAuthentifiees().executer(jeton, () -> Boolean.TRUE);
                } catch (SecurityException sessionInvalide) {
                    erreur(echange, 401, "Session invalide ou expirée.");
                    return;
                } catch (SQLException indisponible) {
                    erreur(echange, 503, "Service temporairement indisponible.");
                    return;
                }
            }

            byte[] corps = echange.getRequestBody().readNBytes(TAILLE_MAX_CORPS + 1);
            if (corps.length > TAILLE_MAX_CORPS) {
                java.util.Arrays.fill(corps, (byte) 0);
                erreur(echange, 413, "Corps HTTP trop volumineux.");
                return;
            }

            DemandeHttp demandeHttp;
            try {
                demandeHttp = json.readValue(corps, DemandeHttp.class);
            } catch (JsonProcessingException invalide) {
                erreur(echange, 400, "Corps JSON invalide.");
                return;
            } finally {
                java.util.Arrays.fill(corps, (byte) 0);
            }

            DemandeCreationSignalement demande;
            try {
                demande = convertir(demandeHttp);
            } catch (IllegalArgumentException invalide) {
                erreur(echange, 400, "Données de création invalides.");
                return;
            }

            try {
                ResultatCreationSignalement resultat;
                if (jeton != null) {
                    resultat = authentification.requetesAuthentifiees().executer(
                            jeton, () -> executerCreation(demande));
                } else {
                    resultat = creation.creer(demande);
                }
                echange.getResponseHeaders().set("Cache-Control", "no-store");
                repondre(echange, resultat.dejaCree() ? 200 : 201, new ReponseCreation(
                        resultat.idSignalement(), resultat.reference(),
                        resultat.dejaCree(), resultat.creeAnonymement()));
            } catch (SecurityException sessionInvalide) {
                erreur(echange, 401, "Session invalide ou expirée.");
            } catch (RouteCreationException e) {
                Throwable cause = e.getCause();
                if (cause instanceof SecurityException) {
                    erreur(echange, 403, "Action non autorisée pour ce compte.");
                } else if (cause instanceof IllegalArgumentException) {
                    erreur(echange, 400, "Données de création invalides.");
                } else {
                    erreur(echange, 503, "Service temporairement indisponible.");
                }
            } catch (IllegalArgumentException invalide) {
                erreur(echange, 400, "Données de création invalides.");
            } catch (SQLException indisponible) {
                erreur(echange, 503, "Service temporairement indisponible.");
            } catch (IOException indisponible) {
                erreur(echange, 503, "Service temporairement indisponible.");
            }
        }
    }

    private ResultatCreationSignalement executerCreation(DemandeCreationSignalement demande)
            throws RouteCreationException {
        try {
            return creation.creer(demande);
        } catch (SQLException | IOException | RuntimeException e) {
            throw new RouteCreationException(e);
        }
    }

    private static DemandeCreationSignalement convertir(DemandeHttp source) {
        if (source == null || source.idOperation == null) {
            throw new IllegalArgumentException("Identifiant d'opération obligatoire.");
        }
        List<ReponseQuestionnaire> reponses = source.reponsesQuestionnaire == null
                ? List.of()
                : source.reponsesQuestionnaire.stream().map(item -> {
                    if (item == null) throw new IllegalArgumentException("Réponse vide.");
                    ReponseQuestionnaire reponse = new ReponseQuestionnaire();
                    reponse.setCodeQuestion(item.codeQuestion);
                    reponse.setValeurReponse(item.valeurReponse);
                    if (item.versionDefinition != null) reponse.setVersionDefinition(item.versionDefinition);
                    return reponse;
                }).toList();

        return new DemandeCreationSignalement(
                source.idOperation, source.titre, source.description, source.typeProbleme,
                source.latitude, source.longitude, source.adresse, source.idZoneManuelle,
                source.creeAnonymement, source.codeSuivi, reponses, List.of());
    }

    private static String bearer(HttpExchange echange) {
        String valeur = echange.getRequestHeaders().getFirst("Authorization");
        if (valeur == null) return null;
        if (valeur.length() < 7 || !valeur.regionMatches(true, 0, "Bearer ", 0, 7)
                || valeur.substring(7).isBlank()) return null;
        return valeur.substring(7).trim();
    }

    private void erreur(HttpExchange echange, int statut, String message) throws IOException {
        repondre(echange, statut, new ServeurHttpBackend.ReponseErreur(message));
    }

    private void repondre(HttpExchange echange, int statut, Object contenu) throws IOException {
        byte[] corps = json.writeValueAsBytes(contenu);
        echange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        echange.getResponseHeaders().set("Cache-Control", "no-store");
        echange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        echange.sendResponseHeaders(statut, corps.length);
        try (var sortie = echange.getResponseBody()) {
            sortie.write(corps);
        }
    }

    public static final class DemandeHttp {
        public UUID idOperation;
        public String titre;
        public String description;
        public TypeProbleme typeProbleme;
        public BigDecimal latitude;
        public BigDecimal longitude;
        public String adresse;
        public Long idZoneManuelle;
        public boolean creeAnonymement;
        public String codeSuivi;
        public List<ReponseHttp> reponsesQuestionnaire;
        public DemandeHttp() { }
    }

    public static final class ReponseHttp {
        public String codeQuestion;
        public String valeurReponse;
        public String versionDefinition;
        public ReponseHttp() { }
    }

    public record ReponseCreation(long idSignalement, String reference,
                                  boolean dejaCree, boolean creeAnonymement) { }
    public record DefinitionHttp(String version, String titre, List<QuestionHttp> questions) { }
    public record QuestionHttp(String code, String intitule, boolean obligatoire, List<OptionHttp> options) { }
    public record OptionHttp(String code, String libelle) { }

    private static final class RouteCreationException extends Exception {
        private RouteCreationException(Exception cause) { super(cause); }
    }
}
