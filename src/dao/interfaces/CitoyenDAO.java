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

    /**
     * Met à jour uniquement adresse et rayon de notification.
     * Le solde de points est géré séparément par setPoints().
     */
    void updateProfile(Citoyen citoyen) throws SQLException;

    /** Met à jour ensemble les trois préférences de canal. */
    void updateNotificationPreferences(
            long citoyenId, boolean inApp, boolean email, boolean sms
    ) throws SQLException;

    /**
     * Remplace le solde de points par une valeur absolue.
     * La valeur doit être supérieure ou égale à zéro, comme dans le modèle.
     */
    void setPoints(long citoyenId, int nouveauSolde) throws SQLException;
}
