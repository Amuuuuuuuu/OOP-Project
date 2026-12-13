package dao.interfaces;

import model.utilisateur.Citoyen;
import model.utilisateur.Employe;
import model.utilisateur.Utilisateur;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Contrat de persistance des données communes à tous les utilisateurs.
 *
 * L'hydratation doit reconstruire le sous-type concret (Citoyen, Agent ou
 * Administrateur) à partir des tables d'héritage correspondantes.
 */
public interface UtilisateurDAO {

    Optional<Utilisateur> findById(long id) throws SQLException;

    Optional<Utilisateur> findByEmail(String email) throws SQLException;

    /**
     * Crée un Citoyen dans utilisateur puis citoyen.
     * L'implémentation doit utiliser une seule transaction JDBC pour les deux
     * insertions et retourner l'identifiant généré dans utilisateur.
     */
    long insertCitoyen(Citoyen citoyen) throws SQLException;

    /**
     * Crée un Employe via la procédure stockée creer_employe, qui gère
     * utilisateur, employe et le sous-type Agent/Administrateur.
     * Le type transmis à la procédure doit être déterminé depuis le sous-type
     * Java réel, sans permettre un type arbitraire. La procédure démarre et
     * valide sa propre transaction : cette méthode ne doit donc pas être
     * appelée à l'intérieur de JdbcTransactionManager.
     */
    long createEmploye(Employe employe) throws SQLException;

    /**
     * Met à jour uniquement les colonnes communes de la table utilisateur
     * (nom, prenom, email et telephone). Les données propres aux sous-types
     * relèvent de contrats de persistance dédiés.
     */
    void updateProfile(Utilisateur utilisateur) throws SQLException;

    /**
     * Reçoit exclusivement un hash déjà calculé par le service d'authentification.
     * Aucun mot de passe en clair ne doit atteindre la couche DAO.
     */
    void updatePasswordHash(long utilisateurId, String passwordHash) throws SQLException;

    void updateActiveStatus(long utilisateurId, boolean actif) throws SQLException;
}
