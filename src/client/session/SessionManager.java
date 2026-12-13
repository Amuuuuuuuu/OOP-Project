package client.session;

/**
 * Holds the authenticated session token in memory for the current app run.
 * Tokens are deliberately not persisted to disk.
 */
public final class SessionManager {

    private String accessToken;

    public synchronized void startSession(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Session token must not be blank");
        }
        this.accessToken = token;
    }

    public synchronized String getAccessToken() {
        return accessToken;
    }

    public synchronized boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public synchronized void clear() {
        accessToken = null;
    }
}
