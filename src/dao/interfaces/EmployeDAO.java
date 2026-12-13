package dao.interfaces;

import model.utilisateur.Employe;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Persistance des attributs communs aux employés dans la table employe.
 * La création reste centralisée dans UtilisateurDAO.createEmploye(), qui
 * appelle la procédure creer_employe.
 */
public interface EmployeDAO {

    Optional<Employe> findById(long employeId) throws SQLException;

    List<Employe> findByServiceId(long serviceId) throws SQLException;

    /** Met à jour matricule, fonction, date de recrutement et service. */
    void updateDetails(Employe employe) throws SQLException;
}
