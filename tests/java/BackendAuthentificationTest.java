package service.authentification;

import dao.interfaces.UtilisateurDAO;
import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;

import java.sql.SQLException;
import java.util.Optional;

/** Vérifie que le point de composition partage un unique contexte de session. */
public final class BackendAuthentificationTest {
    public static void main(String[] args) throws Exception {
        Citoyen citizen = new Citoyen();
        citizen.setId(91);
        citizen.setEmail("backend@example.test");
        citizen.setMotDePasseHash(new HacheurMotDePassePbkdf2().hacher("correct-password".toCharArray()));
        BackendAuthentification backend = new BackendAuthentification(new FakeUtilisateurDAO(citizen));

        SessionAuthentification session = backend.serviceAuthentification()
                .connecter("backend@example.test", "correct-password".toCharArray())
                .orElseThrow(() -> new AssertionError("Valid credentials must create a session."));
        String value = backend.requetesAuthentifiees().executer(
                session.getJeton(),
                () -> backend.contexteAuthentification().getUtilisateurConnecte()
                        .orElseThrow().getEmail());

        if (!"backend@example.test".equals(value)) {
            throw new AssertionError("The request executor and injected service context must share one session manager.");
        }
        if (backend.contexteAuthentification().getUtilisateurConnecte().isPresent()) {
            throw new AssertionError("The request context must be cleared after execution.");
        }
        System.out.println("Backend authentication composition test passed.");
    }

    private static final class FakeUtilisateurDAO implements UtilisateurDAO {
        private final Utilisateur user;
        FakeUtilisateurDAO(Utilisateur user) { this.user = user; }
        public Optional<Utilisateur> findById(long id) throws SQLException {
            return user.getId() == id ? Optional.of(user) : Optional.empty();
        }
        public Optional<Utilisateur> findByEmail(String email) throws SQLException {
            return email.equals(user.getEmail()) ? Optional.of(user) : Optional.empty();
        }
        public long insertCitoyen(Citoyen citizen) { throw new UnsupportedOperationException(); }
        public long createEmploye(Employe employee) { throw new UnsupportedOperationException(); }
        public void updateProfile(Utilisateur utilisateur) { throw new UnsupportedOperationException(); }
        public void updatePasswordHash(long id, String hash) { throw new UnsupportedOperationException(); }
        public void updateActiveStatus(long id, boolean actif) { throw new UnsupportedOperationException(); }
    }
}
