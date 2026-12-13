package service.authentification;

import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Utilisateur;
import service.ContexteAuthentification;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Gestionnaire de sessions en mémoire, côté serveur.
 *
 * Seul le condensat SHA-256 du jeton est conservé. L'identité est rechargée
 * depuis le DAO à chaque activation de contexte, afin de tenir compte d'une
 * désactivation ou d'un changement de rôle intervenu après la connexion.
 */
public final class GestionnaireSessions implements ContexteAuthentification {
    private static final int JETON_OCTETS = 32;

    private final UtilisateurDAO utilisateurDAO;
    private final Duration dureeSession;
    private final Clock clock;
    private final SecureRandom secureRandom;
    private final ConcurrentMap<String, DonneesSession> sessions = new ConcurrentHashMap<>();
    private final ThreadLocal<Utilisateur> utilisateurCourant = new ThreadLocal<>();

    public GestionnaireSessions(UtilisateurDAO utilisateurDAO, Duration dureeSession) {
        this(utilisateurDAO, dureeSession, Clock.systemUTC(), new SecureRandom());
    }

    GestionnaireSessions(UtilisateurDAO utilisateurDAO, Duration dureeSession,
                         Clock clock, SecureRandom secureRandom) {
        if (utilisateurDAO == null || dureeSession == null || dureeSession.isZero()
                || dureeSession.isNegative() || dureeSession.compareTo(Duration.ofDays(1)) > 0
                || clock == null || secureRandom == null) {
            throw new IllegalArgumentException("Configuration du gestionnaire de sessions invalide.");
        }
        this.utilisateurDAO = utilisateurDAO;
        this.dureeSession = dureeSession;
        this.clock = clock;
        this.secureRandom = secureRandom;
    }

    /** Crée une session pour un utilisateur déjà authentifié et actif. */
    public SessionAuthentification creerSession(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() <= 0 || !utilisateur.isActif()) {
            throw new IllegalArgumentException("Un utilisateur persistant et actif est obligatoire.");
        }

        Instant maintenant = clock.instant();
        Instant expiration = maintenant.plus(dureeSession);
        nettoyerSessionsExpirees(maintenant);

        byte[] octetsJeton = new byte[JETON_OCTETS];
        String jeton;
        String empreinte;
        do {
            secureRandom.nextBytes(octetsJeton);
            jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octetsJeton);
            empreinte = empreinteJeton(jeton);
        } while (sessions.putIfAbsent(empreinte,
                new DonneesSession(utilisateur.getId(), maintenant, expiration)) != null);

        java.util.Arrays.fill(octetsJeton, (byte) 0);
        return new SessionAuthentification(jeton, maintenant, expiration);
    }

    /**
     * Active l'identité d'une session uniquement pendant la requête courante.
     * Le scope retourné doit être fermé dans un bloc try-with-resources.
     */
    public Optional<ContexteActif> activerSession(String jeton) throws SQLException {
        if (jeton == null || jeton.isBlank()) return Optional.empty();

        String empreinte = empreinteJeton(jeton);
        DonneesSession donnees = sessions.get(empreinte);
        if (donnees == null) return Optional.empty();

        Instant maintenant = clock.instant();
        if (!maintenant.isBefore(donnees.expireLe)) {
            sessions.remove(empreinte, donnees);
            return Optional.empty();
        }

        Optional<Utilisateur> resultat = utilisateurDAO.findById(donnees.utilisateurId);
        if (resultat.isEmpty() || !resultat.get().isActif()) {
            sessions.remove(empreinte, donnees);
            return Optional.empty();
        }

        // Une déconnexion concurrente pendant le rechargement invalide aussi cette activation.
        if (sessions.get(empreinte) != donnees || !clock.instant().isBefore(donnees.expireLe)) {
            sessions.remove(empreinte, donnees);
            return Optional.empty();
        }

        Utilisateur precedent = utilisateurCourant.get();
        utilisateurCourant.set(resultat.get());
        return Optional.of(new ContexteActif(Thread.currentThread(), precedent));
    }

    /** Invalide immédiatement une session. Une répétition est sans effet. */
    public void deconnecter(String jeton) {
        if (jeton == null || jeton.isBlank()) return;
        sessions.remove(empreinteJeton(jeton));
    }

    /** Retire les sessions expirées sans attendre une requête qui les présente. */
    public void nettoyerSessionsExpirees() {
        nettoyerSessionsExpirees(clock.instant());
    }

    private void nettoyerSessionsExpirees(Instant maintenant) {
        sessions.entrySet().removeIf(entree ->
                !maintenant.isBefore(entree.getValue().expireLe));
    }

    @Override
    public Optional<Utilisateur> getUtilisateurConnecte() {
        return Optional.ofNullable(utilisateurCourant.get());
    }

    private static String empreinteJeton(String jeton) {
        try {
            byte[] empreinte = MessageDigest.getInstance("SHA-256")
                    .digest(jeton.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(empreinte);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponible.", ex);
        }
    }

    private static final class DonneesSession {
        private final long utilisateurId;
        private final Instant creeeLe;
        private final Instant expireLe;

        private DonneesSession(long utilisateurId, Instant creeeLe, Instant expireLe) {
            this.utilisateurId = utilisateurId;
            this.creeeLe = creeeLe;
            this.expireLe = expireLe;
        }
    }

    /** Scope lié au thread de la requête. Sa fermeture restaure le contexte précédent. */
    public final class ContexteActif implements AutoCloseable {
        private final Thread threadCreateur;
        private final Utilisateur utilisateurPrecedent;
        private boolean ferme;

        private ContexteActif(Thread threadCreateur, Utilisateur utilisateurPrecedent) {
            this.threadCreateur = threadCreateur;
            this.utilisateurPrecedent = utilisateurPrecedent;
        }

        @Override
        public void close() {
            if (ferme) return;
            if (Thread.currentThread() != threadCreateur) {
                throw new IllegalStateException(
                        "Le contexte de session doit être fermé sur son thread d'origine.");
            }
            if (utilisateurPrecedent == null) utilisateurCourant.remove();
            else utilisateurCourant.set(utilisateurPrecedent);
            ferme = true;
        }
    }
}
