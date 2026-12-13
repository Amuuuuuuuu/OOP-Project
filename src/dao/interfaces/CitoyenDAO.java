package dao.interfaces;

import model.utilisateur.Citoyen;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Persistance des attributs propres à la table citoyen.
 * La création du compte et de sa ligne citoyen reste atomique dans UtilisateurDAO.
 */
public interface CitoyenDAO {

    Optional<Citoyen> findById(long citoyenId) throws SQLException;

    /** Met à jour adresse, points et rayon de notification. */
    void updateProfile(Citoyen citoyen) throws SQLException;

    /** Met à jour ensemble les trois préférences de canal. */
    void updateNotificationPreferences(
            long citoyenId, boolean inApp, boolean email, boolean sms
    ) throws SQLException;

    /** Ajoute ou retire des points sans permettre un total négatif. */
    void updatePoints(long citoyenId, int points) throws SQLException;
}
