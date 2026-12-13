package dao.interfaces;

import model.geographie.ZoneGeographique;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrat de persistance et de recherche spatiale des zones géographiques. */
public interface ZoneGeographiqueDAO {

    Optional<ZoneGeographique> findById(long id) throws SQLException;

    List<ZoneGeographique> findChildren(long parentZoneId) throws SQLException;

    Optional<ZoneGeographique> findContainingPoint(
            BigDecimal latitude,
            BigDecimal longitude
    ) throws SQLException;

    long insert(ZoneGeographique zone) throws SQLException;

    void update(ZoneGeographique zone) throws SQLException;
}
