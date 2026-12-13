package service.authentification;

import model.utilisateur.Utilisateur;

import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;

/** Façade applicative qui relie l'authentification à la création des sessions. */
public final class ServiceAuthentificationAvecSession {
    private final AuthentificationService authentificationService;
    private final GestionnaireSessions gestionnaireSessions;

    public ServiceAuthentificationAvecSession(AuthentificationService authentificationService,
                                               GestionnaireSessions gestionnaireSessions) {
        if (authentificationService == null || gestionnaireSessions == null) {
            throw new IllegalArgumentException("Services d'authentification obligatoires.");
        }
        this.authentificationService = authentificationService;
        this.gestionnaireSessions = gestionnaireSessions;
    }

    /** Authentifie les identifiants puis crée une session serveur si le compte est valide. */
    public Optional<SessionAuthentification> connecter(String email, char[] motDePasse)
            throws SQLException {
        Optional<Utilisateur> utilisateur =
                authentificationService.authentifier(email, motDePasse);
        return utilisateur.map(gestionnaireSessions::creerSession);
    }

    /** Déconnecte le jeton présenté. */
    public void deconnecter(String jeton) {
        gestionnaireSessions.deconnecter(jeton);
    }

    /** Durée configurée de validité d'une session, utile à la composition du Backend. */
    public static Duration dureeSessionParDefaut() {
        return Duration.ofHours(8);
    }
}
