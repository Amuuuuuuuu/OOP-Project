package dao.interfaces;

import model.utilisateur.Utilisateur;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Contrat d'accès aux données des utilisateurs et de leurs sous-types.
 * Les règles d'authentification et d'autorisation restent dans les Services.
 */
public interface UtilisateurDAO {

    Optional<Utilisateur> findById(long id) throws SQLException;

    Optional<Utilisateur> findByEmail(String email) throws SQLException;

    long insert(Utilisateur utilisateur) throws SQLException;

    void updateProfile(Utilisateur utilisateur) throws SQLException;

    void updatePasswordHash(long utilisateurId, String passwordHash) throws SQLException;

    void updateActiveStatus(long utilisateurId, boolean actif) throws SQLException;
}
