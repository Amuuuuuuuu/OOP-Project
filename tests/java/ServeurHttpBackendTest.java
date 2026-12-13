package backend.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.authentification.BackendAuthentification;
import service.authentification.HacheurMotDePassePbkdf2;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.util.Optional;

/** Tests HTTP de login/logout, erreurs génériques et limites de requête. */
public final class ServeurHttpBackendTest {
    public static void main(String[] args) throws Exception {
        Citoyen citizen = new Citoyen();
        citizen.setId(301);
        citizen.setEmail("http@example.test");
        citizen.setMotDePasseHash(
                new HacheurMotDePassePbkdf2().hacher("correct-password".toCharArray()));
        BackendAuthentification backend = new BackendAuthentification(new FakeUtilisateurDAO(citizen));

        boolean remoteBindingRejected = false;
        try {
            new ServeurHttpBackend(backend, new InetSocketAddress("0.0.0.0", 0));
        } catch (IllegalArgumentException expected) {
            remoteBindingRejected = true;
        }
        assert remoteBindingRejected : "Plain HTTP must not bind to a network interface.";

        try (ServeurHttpBackend server = new ServeurHttpBackend(
                backend, new InetSocketAddress("127.0.0.1", 0))) {
            server.demarrer();
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.getPort();
            ObjectMapper mapper = new ObjectMapper();

            HttpResponse<String> login = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"email\":\"http@example.test\",\"motDePasse\":\"correct-password\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert login.statusCode() == 200 : login.body();
            JsonNode loginJson = mapper.readTree(login.body());
            String token = loginJson.get("jeton").asText();
            assert !token.isBlank();
            assert loginJson.hasNonNull("creeLe");
            assert loginJson.hasNonNull("expireLe");

            HttpResponse<String> wrongPassword = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"email\":\"http@example.test\",\"motDePasse\":\"wrong-password\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongPassword.statusCode() == 401;
            assert mapper.readTree(wrongPassword.body()).get("message").asText()
                    .equals("Identifiants invalides.");

            HttpResponse<String> wrongContentType = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "text/plain")
                            .POST(HttpRequest.BodyPublishers.ofString("{}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongContentType.statusCode() == 415;

            HttpResponse<String> wrongMethod = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assert wrongMethod.statusCode() == 405;

            HttpResponse<String> oversized = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("x".repeat(9000)))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert oversized.statusCode() == 413;

            HttpResponse<String> logout = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/logout"))
                            .header("Authorization", "Bearer " + token)
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert logout.statusCode() == 204;

            boolean revoked = false;
            try {
                backend.requetesAuthentifiees().executer(token, () -> true);
            } catch (SecurityException expected) {
                revoked = true;
            }
            assert revoked : "Logout must revoke the server-side session.";
        }

        System.out.println("ServeurHttpBackendTest: OK");
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        private FakeUtilisateurDAO(Utilisateur user) { this.user = user; }

        @Override public Optional<Utilisateur> findById(long id) throws SQLException {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        @Override public Optional<Utilisateur> findByEmail(String email) throws SQLException {
            return email.equalsIgnoreCase(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        @Override public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        @Override public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        @Override public void updateProfile(Utilisateur utilisateur) { throw new UnsupportedOperationException(); }
        @Override public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        @Override public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }
}
