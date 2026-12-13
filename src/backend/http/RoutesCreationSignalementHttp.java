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
import service.authentification.BackendAuthentification;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Endpoint public/optionnellement authentifié de création idempotente d'un signalement. */
final class RoutesCreationSignalementHttp {
    private static final int TAILLE_MAX_JSON = 32 * 1024;

    private final BackendAuthentification authentification;
    private final CreationSignalementService creation;
    private final QuestionnaireService questionnaire;
    private final ObjectMapper json = new ObjectMapper();

    RoutesCreationSignalementHttp(
            BackendAuthentification authentification, CreationSignalementService creation,
            QuestionnaireService questionnaire) {
        if (authentification == null || creation == null) {
            throw new IllegalArgumentException("Authentification et service de création obligatoires.");
        }
        this.authentification = authentification;
        this.creation = creation;
        this.questionnaire = java.util.Objects.requireNonNull(questionnaire);
    }

    void enregistrer(HttpServer serveur) {
        serveur.createContext("/api/signalements/creation", this::creer);
    }

    private void creer(HttpExchange e) throws IOException {
        try (e) {
            if (!"/api/signalements/creation".equals(e.getRequestURI().getPath())) {
                erreur(e, 404, "Ressource introuvable.");
                return;
            }
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) {
                e.getResponseHeaders().set("Allow", "POST");
                erreur(e, 405, "Méthode HTTP non autorisée.");
                return;
            }
            String contentType = e.getRequestHeaders().getFirst("Content-Type");
            if (contentType == null || !contentType.toLowerCase(Locale.ROOT)
                    .split(";", 2)[0].trim().equals("application/json")) {
                erreur(e, 415, "Content-Type application/json obligatoire.");
                return;
            }

            byte[] body = e.getRequestBody().readNBytes(TAILLE_MAX_JSON + 1);
            if (body.length > TAILLE_MAX_JSON) {
                java.util.Arrays.fill(body, (byte) 0);
                erreur(e, 413, "Corps HTTP trop volumineux.");
                return;
            }

            DemandeHttp demande;
            try {
                demande = json.readValue(body, DemandeHttp.class);
            } catch (JsonProcessingException | RuntimeException invalide) {
                erreur(e, 400, "Corps JSON invalide.");
                return;
            } finally {
                java.util.Arrays.fill(body, (byte) 0);
            }

            String token;
            try { token = bearer(e); }
            catch (IllegalArgumentException invalide) { erreur(e, 400, "En-tête Authorization invalide."); return; }

            DemandeCreationSignalement metier;
            try {
                metier = convertir(demande, questionnaire.chargerDefinitionActive().version());
            } catch (IllegalArgumentException invalide) {
                erreur(e, 400, "Données de création invalides.");
                return;
            } catch (IllegalStateException configurationQuestionnaireInvalide) {
                erreur(e, 503, "Définition du questionnaire temporairement indisponible.");
                return;
            }

            try {
                ResultatCreationSignalement resultat;
                if (token == null) {
                    if (!metier.creeAnonymement()) {
                        erreur(e, 401, "Une session Citoyen est obligatoire pour une création nominative.");
                        return;
                    }
                    resultat = creation.creer(metier);
                } else {
                    resultat = authentification.requetesAuthentifiees().executer(token, () -> {
                        try { return creation.creer(metier); }
                        catch (SQLException | IOException | SecurityException cause) {
                            throw new OperationCreationException(cause);
                        }
                    });
                }
                e.getResponseHeaders().set("Cache-Control", "no-store");
                repondre(e, resultat.dejaCree() ? 200 : 201, resultat);
            } catch (SecurityException sessionInvalide) {
                erreur(e, 401, "Session invalide ou expirée.");
            } catch (OperationCreationException echec) {
                Throwable cause = echec.getCause();
                if (cause instanceof SecurityException) erreur(e, 403, "Création non autorisée pour ce compte.");
                else if (cause instanceof IllegalArgumentException) erreur(e, 400, "Données de création invalides.");
                else erreur(e, 503, "Service temporairement indisponible. Réessayez avec le même idOperation.");
            } catch (IllegalArgumentException | IllegalStateException invalide) {
                erreur(e, 400, "Données de création invalides ou questionnaire incorrect.");
            } catch (SQLException | IOException indisponible) {
                erreur(e, 503, "Service temporairement indisponible. Réessayez avec le même idOperation.");
            }
        }
    }

    private static DemandeCreationSignalement convertir(DemandeHttp d, String versionActive) {
        if (d == null) throw new IllegalArgumentException("Demande obligatoire.");
        UUID operation = UUID.fromString(obligatoire(d.idOperation));
        TypeProbleme type = TypeProbleme.valueOf(obligatoire(d.typeProbleme));
        if (d.latitude == null || d.longitude == null) {
            throw new IllegalArgumentException("Coordonnées obligatoires.");
        }
        List<ReponseQuestionnaire> reponses = d.reponsesQuestionnaire == null ? List.of()
                : d.reponsesQuestionnaire.stream().map(r -> {
                    if (r == null) throw new IllegalArgumentException("Réponse invalide.");
                    ReponseQuestionnaire reponse = new ReponseQuestionnaire();
                    reponse.setCodeQuestion(r.codeQuestion);
                    reponse.setValeurReponse(r.valeurReponse);
                    // La version est imposée par le Backend depuis la définition active.
                    reponse.setVersionDefinition(versionActive);
                    return reponse;
                }).toList();

        return new DemandeCreationSignalement(
                operation, d.titre, d.description, type, d.latitude, d.longitude,
                d.adresse, d.idZoneManuelle, d.creeAnonymement, d.codeSuivi, reponses, List.of());
    }

    private static String obligatoire(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Champ obligatoire.");
        return value.trim();
    }

    private static String bearer(HttpExchange e) {
        String value = e.getRequestHeaders().getFirst("Authorization");
        if (value == null) return null;
        if (value.length() < 7 || !value.regionMatches(true, 0, "Bearer ", 0, 7)
                || value.substring(7).isBlank()) {
            throw new IllegalArgumentException("Authorization invalide.");
        }
        return value.substring(7).trim();
    }

    private void erreur(HttpExchange e, int status, String message) throws IOException {
        repondre(e, status, new ServeurHttpBackend.ReponseErreur(message));
    }

    private void repondre(HttpExchange e, int status, Object value) throws IOException {
        byte[] response = json.writeValueAsBytes(value);
        e.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        e.sendResponseHeaders(status, response.length);
        try (var out = e.getResponseBody()) { out.write(response); }
    }

    private static final class OperationCreationException extends Exception {
        private OperationCreationException(Exception cause) { super(cause); }
    }

    public static final class DemandeHttp {
        public String idOperation;
        public String titre;
        public String description;
        public String typeProbleme;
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
        public ReponseHttp() { }
    }
}
