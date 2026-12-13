package client.http;

import com.sun.net.httpserver.HttpServer;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/** Lightweight HTTP contract test for the JavaFX authentication adapter. */
public final class AuthApiTest {
    public static void main(String[] args) throws Exception {
        AtomicReference<String> loginBody = new AtomicReference<>();
        AtomicReference<String> logoutAuthorization = new AtomicReference<>();

        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/api/auth/login", exchange -> {
            loginBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = """
                    {"jeton":"test-session-token","creeLe":"2026-12-13T10:00:00Z","expireLe":"2026-12-13T18:00:00Z"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) { output.write(response); }
        });
        server.createContext("/api/auth/me", exchange -> {
            if (!"Bearer test-session-token".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                exchange.sendResponseHeaders(401, -1);
                exchange.close();
                return;
            }
            byte[] response = """
                    {"id":42,"nom":"Test","prenom":"Citizen","email":"citizen@example.test","role":"CITOYEN","fonction":null}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) { output.write(response); }
        });
        server.createContext("/api/auth/logout", exchange -> {
            logoutAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });

        server.start();
        try {
            ApiClient client = new ApiClient("http://127.0.0.1:" + server.getAddress().getPort());
            AuthApi authApi = new AuthApi(client);
            char[] password = "Correct-Horse-42!".toCharArray();

            AuthApi.SessionResponse session = authApi.login("citoyen@example.test", password).join();
            java.util.Arrays.fill(password, (char) 0);

            assert "test-session-token".equals(session.jeton()) : "Session token not parsed";
            AuthApi.CurrentUser currentUser = authApi.currentUser(session.jeton()).join();
            assert currentUser.id() == 42 : "Current user ID not parsed";
            assert "CITOYEN".equals(currentUser.role()) : "Current user role not parsed";
            assert loginBody.get().contains("\"email\":\"citoyen@example.test\"")
                    : "Email missing from login request";
            assert loginBody.get().contains("\"motDePasse\":\"Correct-Horse-42!\"")
                    : "Password was not serialized as the expected JSON field";

            authApi.logout(session.jeton()).join();
            assert "Bearer test-session-token".equals(logoutAuthorization.get())
                    : "Logout did not send the Bearer token";

            System.out.println("AuthApiTest: OK");
        } finally {
            server.stop(0);
        }
    }
}
