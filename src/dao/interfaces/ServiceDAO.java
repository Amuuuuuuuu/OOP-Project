package dao.interfaces;

import model.intervention.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrat de persistance des services municipaux. */
public interface ServiceDAO {

    Optional<Service> findById(long id) throws SQLException;

    List<Service> findAllActive() throws SQLException;

    long insert(Service service) throws SQLException;

    void update(Service service) throws SQLException;

    void updateActiveStatus(long serviceId, boolean actif) throws SQLException;
}
