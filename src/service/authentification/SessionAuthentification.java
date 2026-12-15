package service.authentification;

import java.time.Instant;

/**
 * Résultat remis au client après une connexion réussie.
 * Le jeton brut n'est retourné qu'à la création et ne doit jamais être journalisé.
 */
public final class SessionAuthentification {
    private final String jeton;
    private final Instant creeeLe;
    private final Instant expireLe;

    SessionAuthentification(String jeton, Instant creeeLe, Instant expireLe) {
        if (jeton == null || jeton.isBlank() || creeeLe == null || expireLe == null
                || !expireLe.isAfter(creeeLe)) {
            throw new IllegalArgumentException("Données de session invalides.");
        }
        this.jeton = jeton;
        this.creeeLe = creeeLe;
        this.expireLe = expireLe;
    }

    /** Jeton secret à transmettre au Backend lors des requêtes suivantes. */
    public String getJeton() { return jeton; }
    public Instant getCreeeLe() { return creeeLe; }
    public Instant getExpireLe() { return expireLe; }
}
