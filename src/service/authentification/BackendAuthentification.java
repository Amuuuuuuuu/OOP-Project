package service.authentification;

import config.DatabaseConnection;
import dao.interfaces.UtilisateurDAO;
import dao.jdbc.JdbcUtilisateurDAO;
import service.ContexteAuthentification;

import java.time.Duration;
import java.util.Objects;

/**
 * Point de composition du sous-système d'authentification Backend.
 *
 * Toutes les opérations protégées doivent réutiliser cette même instance :
 * le service métier reçoit contexteAuthentification(), tandis que le handler
 * Backend utilise requetesAuthentifiees() pour activer et fermer le contexte
 * autour de chaque requête.
 */
public final class BackendAuthentification {
    private final GestionnaireSessions gestionnaireSessions;
    private final ServiceAuthentificationAvecSession serviceAuthentification;
    private final GestionnaireRequetesAuthentifiees requetesAuthentifiees;

    public BackendAuthentification(UtilisateurDAO utilisateurDAO) {
        this(utilisateurDAO, ServiceAuthentificationAvecSession.dureeSessionParDefaut());
    }

    public BackendAuthentification(UtilisateurDAO utilisateurDAO, Duration dureeSession) {
        Objects.requireNonNull(utilisateurDAO, "Le DAO utilisateur est obligatoire.");
        Objects.requireNonNull(dureeSession, "La durée de session est obligatoire.");

        AuthentificationService authentification = new AuthentificationService(
                utilisateurDAO, new HacheurMotDePassePbkdf2());
        this.gestionnaireSessions = new GestionnaireSessions(utilisateurDAO, dureeSession);
        this.serviceAuthentification = new ServiceAuthentificationAvecSession(
                authentification, gestionnaireSessions);
        this.requetesAuthentifiees =
                new GestionnaireRequetesAuthentifiees(gestionnaireSessions);
    }

    /** Configuration de production : JDBC utilise les variables CIVITRACK_DB_*. */
    public static BackendAuthentification creerDepuisConfiguration() {
        return new BackendAuthentification(new JdbcUtilisateurDAO());
    }

    /** Même contexte à injecter dans tous les Services qui exigent une identité. */
    public ContexteAuthentification contexteAuthentification() {
        return gestionnaireSessions;
    }

    public ServiceAuthentificationAvecSession serviceAuthentification() {
        return serviceAuthentification;
    }

    /** Frontière à utiliser par les handlers pour chaque requête protégée. */
    public GestionnaireRequetesAuthentifiees requetesAuthentifiees() {
        return requetesAuthentifiees;
    }

    /** Exposé pour les opérations Backend de maintenance et les tests. */
    public GestionnaireSessions gestionnaireSessions() {
        return gestionnaireSessions;
    }
}
