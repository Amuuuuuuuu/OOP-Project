package backend;

import backend.http.ServeurHttpBackend;
import service.authentification.BackendAuthentification;

import java.io.IOException;

/** Point d'entrée du Backend HTTP local CiviTrack. */
public final class BackendHttpApplication {
    private BackendHttpApplication() { }

    public static void main(String[] args) throws IOException {
        int port = lirePort(System.getenv().getOrDefault("CIVITRACK_HTTP_PORT", "8080"));
        long reconciliationSeconds = lireIntervalleReconciliation(
                System.getenv().getOrDefault("CIVITRACK_RECONCILIATION_INTERVAL_SECONDS", "300"));
        BackendAuthentification authentification =
                BackendAuthentification.creerDepuisConfiguration();
        BackendServices services = new BackendServices(authentification);
        ServeurHttpBackend serveur = new ServeurHttpBackend(
                authentification, services.signalements(), services.notifications(), services.piecesJointes(),
                services.creationSignalement(), services.questionnaire(), ServeurHttpBackend.adresseLocale(port));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                serveur.close();
            } finally {
                services.close();
            }
        }, "civitrack-http-shutdown"));
        services.demarrerReconciliation(java.time.Duration.ofSeconds(reconciliationSeconds));
        serveur.demarrer();
        System.out.println("CiviTrack Backend HTTP démarré sur loopback, port " + serveur.getPort());
    }

    private static long lireIntervalleReconciliation(String valeur) {
        try {
            long secondes = Long.parseLong(valeur);
            if (secondes < 1 || secondes > 86400) throw new NumberFormatException();
            return secondes;
        } catch (NumberFormatException invalide) {
            throw new IllegalArgumentException(
                    "CIVITRACK_RECONCILIATION_INTERVAL_SECONDS doit être compris entre 1 et 86400.");
        }
    }

    private static int lirePort(String valeur) {
        try {
            int port = Integer.parseInt(valeur);
            if (port < 1 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException invalide) {
            throw new IllegalArgumentException("CIVITRACK_HTTP_PORT doit être compris entre 1 et 65535.");
        }
    }
}
