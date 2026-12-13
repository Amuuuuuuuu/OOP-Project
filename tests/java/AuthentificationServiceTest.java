import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;
import service.authentification.AuthentificationService;
import service.authentification.HacheurMotDePassePbkdf2;

import java.util.Optional;

/** Tests unitaires du hachage PBKDF2 et du service d'authentification. */
public final class AuthentificationServiceTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        HacheurMotDePassePbkdf2 hacheur = new HacheurMotDePassePbkdf2();
        char[] secret = "CorrectHorseBattery9!".toCharArray();
        String hash = hacheur.hacher(secret);
        check(!hash.contains("CorrectHorseBattery9!"), "the clear password is not stored");
        check(hacheur.verifier(secret, hash), "the correct password is accepted");
        check(!hacheur.verifier("WrongPassword9!".toCharArray(), hash),
                "a wrong password is rejected");
        check(!hash.equals(hacheur.hacher(secret)), "each password hash uses a fresh salt");
        check(!hacheur.verifier(secret, "legacy-plaintext"), "legacy plaintext is not accepted");

        Citoyen citizen = new Citoyen();
        citizen.setId(7);
        citizen.setEmail("user@example.test");
        citizen.setMotDePasseHash(hash);
        FakeUtilisateurDAO dao = new FakeUtilisateurDAO(citizen);
        AuthentificationService service = new AuthentificationService(dao, hacheur);

        Optional<Utilisateur> authenticated =
                service.authentifier(" USER@EXAMPLE.TEST ", secret);
        check(authenticated.isPresent() && authenticated.get().getId() == 7,
                "email is normalized and active user is authenticated");
        check(dao.lastEmail.equals("user@example.test"), "normalized email reaches the DAO");

        check(service.authentifier("user@example.test", "WrongPassword9!".toCharArray()).isEmpty(),
                "wrong password returns generic failure");
        check(service.authentifier("missing@example.test", secret).isEmpty(),
                "unknown account returns generic failure");

        citizen.desactiverCompte();
        check(service.authentifier("user@example.test", secret).isEmpty(),
                "disabled account cannot authenticate");

        check(service.authentifier(null, secret).isEmpty(),
                "missing email returns generic failure");
        check(service.authentifier("user@example.test", null).isEmpty(),
                "missing password returns generic failure");

        System.out.println("Authentication service tests passed: " + assertions + " assertions.");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        private String lastEmail;

        FakeUtilisateurDAO(Utilisateur user) { this.user = user; }

        public Optional<Utilisateur> findById(long id) {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        public Optional<Utilisateur> findByEmail(String email) {
            lastEmail = email;
            return email.equals(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        public void updateProfile(Utilisateur utilisateur) { throw new UnsupportedOperationException(); }
        public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }
}
