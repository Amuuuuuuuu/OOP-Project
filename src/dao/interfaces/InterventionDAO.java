package dao.interfaces;

import model.intervention.Intervention;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrat de persistance des interventions. */
public interface InterventionDAO {

    Optional<Intervention> findById(long id) throws SQLException;

    List<Intervention> findBySignalementId(long signalementId) throws SQLException;

    long insert(Intervention intervention) throws SQLException;

    void update(Intervention intervention) throws SQLException;
}
