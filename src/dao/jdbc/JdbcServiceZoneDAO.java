package dao.jdbc;

import dao.interfaces.ServiceZoneDAO;
import model.enums.TypeZone;
import model.geographie.ZoneGeographique;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Implémentation JDBC de l'association composite service_zone. */
public class JdbcServiceZoneDAO extends JdbcDaoSupport implements ServiceZoneDAO {

    public JdbcServiceZoneDAO() {
        super();
    }

    public JdbcServiceZoneDAO(Connection connection) {
        super(connection);
    }

    @Override
    public List<ZoneGeographique> findZonesByServiceId(long serviceId) throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT z.id_zone, z.id_zone_parent, z.nom, z.type_zone,
                       z.code_postal, z.description,
                       ST_AsText(z.limites_geographiques, 'axis-order=long-lat') AS limites_wkt
                  FROM service_zone sz
                  JOIN zone_geographique z ON z.id_zone = sz.id_zone
                 WHERE sz.id_service = ?
                 ORDER BY z.nom, z.id_zone
                """;
            List<ZoneGeographique> zones = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, serviceId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        zones.add(mapZone(rs));
                    }
                }
            }
            return zones;
        });
    }

    @Override
    public List<Long> findServiceIdsByZoneId(long zoneId) throws SQLException {
        return withConnection(connection -> {
            String sql = """
                SELECT id_service
                  FROM service_zone
                 WHERE id_zone = ?
                 ORDER BY id_service
                """;
            List<Long> serviceIds = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, zoneId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        serviceIds.add(rs.getLong("id_service"));
                    }
                }
            }
            return serviceIds;
        });
    }

    @Override
    public void addZoneToService(long serviceId, long zoneId) throws SQLException {
        withConnection(connection -> {
            String sql = "INSERT INTO service_zone (id_service, id_zone) VALUES (?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, serviceId);
                statement.setLong(2, zoneId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void removeZoneFromService(long serviceId, long zoneId) throws SQLException {
        withConnection(connection -> {
            String sql = "DELETE FROM service_zone WHERE id_service = ? AND id_zone = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, serviceId);
                statement.setLong(2, zoneId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private static ZoneGeographique mapZone(ResultSet rs) throws SQLException {
        ZoneGeographique zone = new ZoneGeographique();
        zone.setId(rs.getLong("id_zone"));
        zone.setNom(rs.getString("nom"));
        zone.setTypeZone(TypeZone.valueOf(rs.getString("type_zone")));
        zone.setCodePostal(rs.getString("code_postal"));
        zone.setDescription(rs.getString("description"));
        zone.setLimitesGeographiques(rs.getString("limites_wkt"));

        long parentId = rs.getLong("id_zone_parent");
        if (!rs.wasNull()) {
            ZoneGeographique parent = new ZoneGeographique();
            parent.setId(parentId);
            zone.setParent(parent);
        }
        return zone;
    }
}
