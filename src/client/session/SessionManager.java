package client.session;

import client.http.AuthApi.CurrentUser;

/** Holds the authenticated session and server-resolved profile in memory only. */
public final class SessionManager {
    private String accessToken;
    private CurrentUser currentUser;

    public synchronized void startSession(String token) {
        startSession(token, null);
    }

    public synchronized void startSession(String token, CurrentUser user) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Session token must not be blank");
        }
        this.accessToken = token;
        this.currentUser = user;
    }

    public synchronized String getAccessToken() { return accessToken; }
    public synchronized CurrentUser getCurrentUser() { return currentUser; }
    public synchronized boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public synchronized void clear() {
        accessToken = null;
        currentUser = null;
    }
}
