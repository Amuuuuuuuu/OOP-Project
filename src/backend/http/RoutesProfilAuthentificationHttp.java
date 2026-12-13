package backend.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.authentification.BackendAuthentification;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

/** Exposes the identity resolved by the authenticated server-side session. */
final class RoutesProfilAuthentificationHttp {
    private final BackendAuthentification authentification;
    private final ObjectMapper json = new ObjectMapper();

    RoutesProfilAuthentificationHttp(BackendAuthentification authentification) {
        this.authentification = java.util.Objects.requireNonNull(authentification);
    }

    void enregistrer(HttpServer serveur) {
        serveur.createContext("/api/auth/me", this::profilCourant);
    }

    private void profilCourant(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"/api/auth/me".equals(exchange.getRequestURI().getPath())) {
                repondre(exchange, 404, new ServeurHttpBackend.ReponseErreur("Ressource introuvable."));
                return;
            }
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                repondre(exchange, 405, new ServeurHttpBackend.ReponseErreur("Méthode HTTP non autorisée."));
                return;
            }

            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            if (authorization == null || authorization.length() < 7
                    || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                    || authorization.substring(7).isBlank()) {
                repondre(exchange, 401, new ServeurHttpBackend.ReponseErreur("Authentification Bearer obligatoire."));
                return;
            }

            try {
                ProfilUtilisateur profil = authentification.requetesAuthentifiees().executer(
                        authorization.substring(7).trim(),
                        () -> authentification.contexteAuthentification().getUtilisateurConnecte()
                                .map(RoutesProfilAuthentificationHttp::dto)
                                .orElseThrow(() -> new SecurityException("Contexte utilisateur absent.")));
                repondre(exchange, 200, profil);
            } catch (SecurityException invalide) {
                repondre(exchange, 401, new ServeurHttpBackend.ReponseErreur("Session invalide ou expirée."));
            } catch (SQLException indisponible) {
                repondre(exchange, 503, new ServeurHttpBackend.ReponseErreur("Service temporairement indisponible."));
            }
        }
    }

    private static ProfilUtilisateur dto(Utilisateur utilisateur) {
        String role;
        if (utilisateur instanceof Citoyen) role = "CITOYEN";
        else if (utilisateur instanceof Agent) role = "AGENT";
        else if (utilisateur instanceof Administrateur) role = "ADMINISTRATEUR";
        else throw new IllegalStateException("Type utilisateur non pris en charge.");

        Employe employe = utilisateur instanceof Employe value ? value : null;
        return new ProfilUtilisateur(
                utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(),
                utilisateur.getEmail(), role,
                employe == null ? null : employe.getFonction());
    }

    private void repondre(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = json.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    public record ProfilUtilisateur(long id, String nom, String prenom,
                                    String email, String role, String fonction) { }
}
