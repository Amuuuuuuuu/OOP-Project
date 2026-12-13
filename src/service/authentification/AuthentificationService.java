package service.authentification;

import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Utilisateur;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/**
 * Authentifie un compte sans révéler si l'adresse existe ou si le compte est désactivé.
 * La gestion des sessions et l'exposition HTTP restent dans la couche Backend.
 */
public final class AuthentificationService {
    private final UtilisateurDAO utilisateurDAO;
    private final HacheurMotDePasse hacheur;
    private final String empreinteLeurre;

    public AuthentificationService(UtilisateurDAO utilisateurDAO, HacheurMotDePasse hacheur) {
        if (utilisateurDAO == null || hacheur == null) {
            throw new IllegalArgumentException("DAO utilisateur et hacheur obligatoires.");
        }
        this.utilisateurDAO = utilisateurDAO;
        this.hacheur = hacheur;
        this.empreinteLeurre = creerEmpreinteLeurre(hacheur);
    }

    /**
     * Retourne un utilisateur uniquement si le mot de passe est correct et le compte actif.
     * Une absence de résultat représente toujours un échec d'authentification générique.
     */
    public Optional<Utilisateur> authentifier(String email, char[] motDePasse)
            throws SQLException {
        if (motDePasse == null || motDePasse.length == 0) {
            hacheur.verifier(new char[]{'x'}, empreinteLeurre);
            return Optional.empty();
        }

        if (email == null || email.isBlank()) {
            hacheur.verifier(motDePasse, empreinteLeurre);
            return Optional.empty();
        }

        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        Optional<Utilisateur> resultat = utilisateurDAO.findByEmail(emailNormalise);

        if (resultat.isEmpty()) {
            hacheur.verifier(motDePasse, empreinteLeurre);
            return Optional.empty();
        }

        Utilisateur utilisateur = resultat.get();
        boolean motDePasseCorrect = hacheur.verifier(
                motDePasse, utilisateur.getMotDePasseHash()
        );

        if (!motDePasseCorrect || !utilisateur.isActif()) {
            return Optional.empty();
        }
        return Optional.of(utilisateur);
    }

    private static String creerEmpreinteLeurre(HacheurMotDePasse hacheur) {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        char[] motDePasseLeurre = Base64.getEncoder().encodeToString(secret).toCharArray();
        try {
            return hacheur.hacher(motDePasseLeurre);
        } finally {
            java.util.Arrays.fill(secret, (byte) 0);
            java.util.Arrays.fill(motDePasseLeurre, '\\0');
        }
    }
}
