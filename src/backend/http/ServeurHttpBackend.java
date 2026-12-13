package backend.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import service.authentification.BackendAuthentification;
import service.authentification.SessionAuthentification;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * API HTTP minimale du Backend CiviTrack.
 *
 * Cette première version expose uniquement login/logout. Par défaut, le helper
 * de création locale lie le serveur à loopback : le client JavaFX local peut
 * l'appeler sans exposer le port sur le réseau.
 */
public final class ServeurHttpBackend implements AutoCloseable {
    private static final int TAILLE_MAX_CORPS = 8 * 1024;

    private final BackendAuthentification authentification;
    private final HttpServer serveur;
    private final ExecutorService executant;
    private final ObjectMapper json = new ObjectMapper();

    public ServeurHttpBackend(BackendAuthentification authentification,
                              InetSocketAddress adresse) throws IOException {
        this(authentification, null, null, adresse);
    }

    /** Construit le serveur avec les Services métier exposés par l'API. */
    public ServeurHttpBackend(BackendAuthentification authentification,
                              service.SignalementService signalements,
                              service.NotificationService notifications,
                              InetSocketAddress adresse) throws IOException {
        this(authentification, signalements, notifications, null, null, null, adresse);
    }

    /** Construit le serveur avec les Services métier disponibles dans l'application. */
    public ServeurHttpBackend(BackendAuthentification authentification,
                              service.SignalementService signalements,
                              service.NotificationService notifications,
                              service.PieceJointeService piecesJointes,
                              InetSocketAddress adresse) throws IOException {
        this(authentification, signalements, notifications, piecesJointes, null, null, adresse);
    }

    /** Construit le serveur avec les routes de création de signalement disponibles. */
    public ServeurHttpBackend(BackendAuthentification authentification,
                              service.SignalementService signalements,
                              service.NotificationService notifications,
                              service.PieceJointeService piecesJointes,
                              service.CreationSignalementService creationSignalement,
                              service.QuestionnaireService questionnaire,
                              InetSocketAddress adresse) throws IOException {
        if (authentification == null || adresse == null) {
            throw new IllegalArgumentException("Authentification et adresse HTTP obligatoires.");
        }
        if (adresse.getAddress() == null || !adresse.getAddress().isLoopbackAddress()) {
            throw new IllegalArgumentException(
                    "Le serveur HTTP sans TLS doit rester lié à loopback.");
        }
        this.authentification = authentification;
        this.serveur = HttpServer.create(adresse, 0);
        this.executant = Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors()));
        this.serveur.setExecutor(executant);
        this.serveur.createContext("/api/auth/login", this::connecter);
        this.serveur.createContext("/api/auth/logout", this::deconnecter);
        new RoutesProfilAuthentificationHttp(authentification).enregistrer(serveur);
        new RoutesMetierHttp(authentification, signalements, notifications).enregistrer(serveur);
        if (piecesJointes != null) {
            new RoutesPiecesJointesHttp(authentification, piecesJointes).enregistrer(serveur);
        }
        if (creationSignalement != null) {
            new RoutesCreationSignalementHttp(authentification, creationSignalement, questionnaire)
                    .enregistrer(serveur);
        }
    }

    /** Construit une adresse locale non exposée aux autres machines du réseau. */
    public static InetSocketAddress adresseLocale(int port) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port HTTP invalide.");
        }
        return new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
    }

    public void demarrer() {
        serveur.start();
    }

    public int getPort() {
        return serveur.getAddress().getPort();
    }

    private void connecter(HttpExchange echange) throws IOException {
        try (echange) {
            if (!cheminExact(echange, "/api/auth/login")) {
                repondreErreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"POST".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "POST");
                repondreErreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            if (!estJson(echange.getRequestHeaders())) {
                repondreErreur(echange, 415, "Content-Type application/json obligatoire.");
                return;
            }

            byte[] corps;
            try {
                corps = lireCorpsLimite(echange);
            } catch (CorpsTropGrandException tropGrand) {
                repondreErreur(echange, 413, "Corps HTTP trop volumineux.");
                return;
            }
            DemandeConnexion demande;
            try {
                demande = json.readValue(corps, DemandeConnexion.class);
            } catch (JsonProcessingException invalide) {
                repondreErreur(echange, 400, "Corps JSON invalide.");
                return;
            } finally {
                Arrays.fill(corps, (byte) 0);
            }

            if (demande == null || demande.email == null || demande.motDePasse == null
                    || demande.motDePasse.length == 0) {
                if (demande != null && demande.motDePasse != null) {
                    Arrays.fill(demande.motDePasse, '\0');
                }
                repondreErreur(echange, 400, "Email et mot de passe obligatoires.");
                return;
            }

            try {
                Optional<SessionAuthentification> session =
                        authentification.serviceAuthentification()
                                .connecter(demande.email, demande.motDePasse);
                if (session.isEmpty()) {
                    repondreErreur(echange, 401, "Identifiants invalides.");
                    return;
                }
                SessionAuthentification valeur = session.get();
                repondreJson(echange, 200, new ReponseConnexion(
                        valeur.getJeton(), valeur.getCreeeLe().toString(), valeur.getExpireLe().toString()));
            } catch (SQLException indisponible) {
                repondreErreur(echange, 503, "Service temporairement indisponible.");
            } finally {
                Arrays.fill(demande.motDePasse, '\0');
            }
        }
    }

    private void deconnecter(HttpExchange echange) throws IOException {
        try (echange) {
            if (!cheminExact(echange, "/api/auth/logout")) {
                repondreErreur(echange, 404, "Ressource introuvable.");
                return;
            }
            if (!"POST".equalsIgnoreCase(echange.getRequestMethod())) {
                echange.getResponseHeaders().set("Allow", "POST");
                repondreErreur(echange, 405, "Méthode HTTP non autorisée.");
                return;
            }
            String autorisation = echange.getRequestHeaders().getFirst("Authorization");
            if (autorisation == null || autorisation.length() < 7
                    || !autorisation.regionMatches(true, 0, "Bearer ", 0, 7)
                    || autorisation.substring(7).isBlank()) {
                repondreErreur(echange, 401, "Jeton Bearer obligatoire.");
                return;
            }
            authentification.serviceAuthentification().deconnecter(autorisation.substring(7).trim());
            echange.getResponseHeaders().set("Cache-Control", "no-store");
            echange.sendResponseHeaders(204, -1);
        }
    }

    private static boolean cheminExact(HttpExchange echange, String attendu) {
        return attendu.equals(echange.getRequestURI().getPath());
    }

    private static boolean estJson(Headers headers) {
        String type = headers.getFirst("Content-Type");
        return type != null && type.toLowerCase(java.util.Locale.ROOT)
                .split(";", 2)[0].trim().equals("application/json");
    }

    private static byte[] lireCorpsLimite(HttpExchange echange) throws IOException {
        byte[] corps = echange.getRequestBody().readNBytes(TAILLE_MAX_CORPS + 1);
        if (corps.length > TAILLE_MAX_CORPS) {
            Arrays.fill(corps, (byte) 0);
            throw new CorpsTropGrandException();
        }
        return corps;
    }

    private void repondreErreur(HttpExchange echange, int statut, String message) throws IOException {
        repondreJson(echange, statut, new ReponseErreur(message));
    }

    private void repondreJson(HttpExchange echange, int statut, Object contenu) throws IOException {
        byte[] corps = json.writeValueAsBytes(contenu);
        Headers headers = echange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        echange.sendResponseHeaders(statut, corps.length);
        try (var sortie = echange.getResponseBody()) {
            sortie.write(corps);
        }
    }

    @Override
    public void close() {
        serveur.stop(0);
        executant.shutdownNow();
    }

    /** DTO interne : Jackson remplit directement le tableau de caractères. */
    public static final class DemandeConnexion {
        public String email;
        public char[] motDePasse;
        public DemandeConnexion() { }
    }

    public record ReponseConnexion(String jeton, String creeLe, String expireLe) { }
    public record ReponseErreur(String message) { }

    private static final class CorpsTropGrandException extends IOException {
        private CorpsTropGrandException() {
            super("Corps HTTP trop volumineux.");
        }
    }
}
