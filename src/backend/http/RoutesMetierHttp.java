package backend.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dao.interfaces.NotificationDAO;
import dao.interfaces.UtilisateurDAO;
import model.notification.Notification;
import service.NotificationService;
import service.SignalementService;
import service.authentification.BackendAuthentification;
import service.authentification.GestionnaireRequetesAuthentifiees;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Enregistre les routes métier HTTP en s'appuyant exclusivement sur les Services. */
final class RoutesMetierHttp {
    private static final int TAILLE_MAX_CORPS = 4 * 1024;
    private static final Pattern DECISION = Pattern.compile(
            "^/api/signalements/([1-9][0-9]*)/(valider|rejeter)$");

    private final BackendAuthentification authentification;
    private final SignalementService signalements;
    private final NotificationService notifications;
    private final ObjectMapper json = new ObjectMapper();

    RoutesMetierHttp(BackendAuthentification authentification,
                     SignalementService signalements,
                     NotificationService notifications) {
        if (authentification == null) throw new IllegalArgumentException("Authentification obligatoire.");
        this.authentification = authentification;
        this.signalements = signalements;
        this.notifications = notifications;
    }

    void enregistrer(HttpServer serveur) {
        if (notifications != null) {
            serveur.createContext("/api/notifications", this::notifications);
        }
        if (signalements != null) {
            serveur.createContext("/api/signalements", this::decisionSignalement);
        }
    }

    private void notifications(HttpExchange echange) throws IOException {
        try (echange) {
            String chemin = echange.getRequestURI().getPath();
            if (!"/api/notifications".equals(chemin)
                    && !"/api/notifications/unread".equals(chemin)) {
                erreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"GET".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "GET");
                erreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            String jeton = bearer(echange);
            if (jeton == null) {
                erreur(echange, 401, "Authentification Bearer obligatoire.");
                return;
            }
            try {
                List<Notification> resultat = authentification.requetesAuthentifiees()
                        .executer(jeton, () -> "/api/notifications/unread".equals(chemin)
                                ? notifications.consulterNotificationsNonLues()
                                : notifications.consulterNotifications());
                repondre(echange, 200, resultat.stream().map(RoutesMetierHttp::dto).toList());
            } catch (SecurityException refuse) {
                erreur(echange, 401, "Session invalide ou expirée.");
            } catch (SQLException indisponible) {
                erreur(echange, 503, "Service temporairement indisponible.");
            }
        }
    }

    private void decisionSignalement(HttpExchange echange) throws IOException {
        try (echange) {
            Matcher matcher = DECISION.matcher(echange.getRequestURI().getPath());
            if (!matcher.matches()) {
                erreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"POST".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "POST");
                erreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            String jeton = bearer(echange);
            if (jeton == null) {
                erreur(echange, 401, "Authentification Bearer obligatoire.");
                return;
            }
            String contentType = echange.getRequestHeaders().getFirst("Content-Type");
            if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT)
                    .split(";", 2)[0].trim().equals("application/json")) {
                erreur(echange, 415, "Content-Type application/json obligatoire.");
                return;
            }
            long id;
            try {
                id = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException invalide) {
                erreur(echange, 400, "Identifiant invalide.");
                return;
            }
            byte[] corps = echange.getRequestBody().readNBytes(TAILLE_MAX_CORPS + 1);
            if (corps.length > TAILLE_MAX_CORPS) {
                java.util.Arrays.fill(corps, (byte) 0);
                erreur(echange, 413, "Corps HTTP trop volumineux.");
                return;
            }
            DecisionDemande demande;
            try {
                if (corps.length == 0) demande = new DecisionDemande();
                else demande = json.readValue(corps, DecisionDemande.class);
            } catch (JsonProcessingException invalide) {
                erreur(echange, 400, "Corps JSON invalide.");
                return;
            } finally {
                java.util.Arrays.fill(corps, (byte) 0);
            }
            String commentaire = demande == null ? null : demande.commentaire;
            try {
                authentification.requetesAuthentifiees().<Void, OperationRouteException>executer(jeton, () -> {
                    try {
                        if ("valider".equals(matcher.group(2))) {
                            signalements.valider(id, commentaire);
                        } else {
                            signalements.rejeter(id, commentaire);
                        }
                    } catch (SecurityException | SQLException e) {
                        throw new OperationRouteException(e);
                    }
                    return null;
                });
                echange.getResponseHeaders().set("Cache-Control", "no-store");
                echange.sendResponseHeaders(204, -1);
            } catch (OperationRouteException e) {
                if (e.getCause() instanceof SecurityException) {
                    erreur(echange, 403, "Action non autorisée pour ce compte.");
                } else {
                    erreur(echange, 503, "Service temporairement indisponible.");
                }
            } catch (SecurityException sessionInvalide) {
                erreur(echange, 401, "Session invalide ou expirée.");
            } catch (IllegalArgumentException | IllegalStateException invalide) {
                erreur(echange, 409, "Décision impossible pour ce signalement.");
            } catch (SQLException indisponible) {
                erreur(echange, 503, "Service temporairement indisponible.");
            }
        }
    }

    private static String bearer(HttpExchange echange) {
        String valeur = echange.getRequestHeaders().getFirst("Authorization");
        if (valeur == null || valeur.length() < 7
                || !valeur.regionMatches(true, 0, "Bearer ", 0, 7)
                || valeur.substring(7).isBlank()) return null;
        return valeur.substring(7).trim();
    }

    private static NotificationDto dto(Notification n) {
        return new NotificationDto(n.getId(), n.getTitre(), n.getContenu(),
                date(n.getDateCreation()), date(n.getDateEnvoi()), date(n.getDateLecture()),
                n.getType() == null ? null : n.getType().name(),
                n.getCanal() == null ? null : n.getCanal().name(),
                n.getStatutEnvoi() == null ? null : n.getStatutEnvoi().name(),
                n.getSignalement() == null ? null : n.getSignalement().getId(),
                n.getIntervention() == null ? null : n.getIntervention().getId());
    }

    private static String date(LocalDateTime valeur) {
        return valeur == null ? null : valeur.toString();
    }

    private void erreur(HttpExchange echange, int statut, String message) throws IOException {
        repondre(echange, statut, new ServeurHttpBackend.ReponseErreur(message));
    }

    private void repondre(HttpExchange echange, int statut, Object objet) throws IOException {
        byte[] corps = json.writeValueAsBytes(objet);
        echange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        echange.getResponseHeaders().set("Cache-Control", "no-store");
        echange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        echange.sendResponseHeaders(statut, corps.length);
        try (var sortie = echange.getResponseBody()) {
            sortie.write(corps);
        }
    }

    public static final class DecisionDemande {
        public String commentaire;
        public DecisionDemande() { }
    }

    public record NotificationDto(long id, String titre, String contenu,
                                  String dateCreation, String dateEnvoi, String dateLecture,
                                  String type, String canal, String statutEnvoi,
                                  Long signalementId, Long interventionId) { }

    private static final class OperationRouteException extends Exception {
        private OperationRouteException(Exception cause) { super(cause); }
    }
}
