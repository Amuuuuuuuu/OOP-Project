package client.http;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

/** HTTP adapter for the Backend authentication routes. */
public final class AuthApi {
    private final ApiClient apiClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public AuthApi(ApiClient apiClient) {
        this.apiClient = java.util.Objects.requireNonNull(apiClient);
    }

    public CompletableFuture<SessionResponse> login(String email, char[] password) {
        if (email == null || email.isBlank() || password == null || password.length == 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Email et mot de passe obligatoires."));
        }
        try {
            String body = mapper.writeValueAsString(new LoginRequest(email.trim(), password));
            return apiClient.postJsonAsync("/api/auth/login", body, null)
                    .thenApply(this::readSession);
        } catch (Exception error) {
            return CompletableFuture.failedFuture(error);
        }
    }

    public CompletableFuture<CurrentUser> currentUser(String token) {
        return apiClient.getAsync("/api/auth/me", token).thenApply(response -> {
            if (response.statusCode() != 200) {
                throw new ApiException(response.statusCode(),
                        extractMessage(response.body(), "Impossible de charger le profil utilisateur."));
            }
            try {
                CurrentUser user = mapper.readValue(response.body(), CurrentUser.class);
                if (user.id() <= 0 || user.role() == null || user.role().isBlank()) {
                    throw new IllegalStateException("Profil utilisateur incomplet.");
                }
                return user;
            } catch (Exception error) {
                throw new IllegalStateException("Réponse du profil Backend invalide.", error);
            }
        });
    }

    public CompletableFuture<Void> logout(String token) {
        return apiClient.postJsonAsync("/api/auth/logout", "{}", token)
                .thenApply(response -> {
                    if (response.statusCode() != 204) {
                        throw new ApiException(response.statusCode(),
                                extractMessage(response.body(), "Échec de la déconnexion."));
                    }
                    return null;
                });
    }

    private SessionResponse readSession(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new ApiException(response.statusCode(),
                    extractMessage(response.body(), "Connexion impossible."));
        }
        try {
            SessionResponse session = mapper.readValue(response.body(), SessionResponse.class);
            if (session.jeton() == null || session.jeton().isBlank()) {
                throw new IllegalStateException("Réponse de session invalide.");
            }
            return session;
        } catch (Exception error) {
            throw new IllegalStateException("Réponse du Backend invalide.", error);
        }
    }

    private String extractMessage(String body, String fallback) {
        try {
            ApiError error = mapper.readValue(body, ApiError.class);
            return error.message() == null || error.message().isBlank() ? fallback : error.message();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private record LoginRequest(String email, char[] motDePasse) { }
    private record ApiError(String message) { }
    public record SessionResponse(String jeton, String creeLe, String expireLe) { }
    public record CurrentUser(long id, String nom, String prenom, String email, String role, String fonction) { }

    public static final class ApiException extends RuntimeException {
        private final int statusCode;

        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() { return statusCode; }
    }
}
