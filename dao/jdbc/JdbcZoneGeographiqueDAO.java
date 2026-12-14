package dao.jdbc;

import dao.interfaces.ZoneGeographiqueDAO;
import model.enums.TypeZone;
import model.geographie.ZoneGeographique;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC, y compris les opérations spatiales WGS 84. */
public class JdbcZoneGeographiqueDAO extends JdbcDaoSupport implements ZoneGeographiqueDAO {

    private static final String SELECT_COLUMNS = """
        SELECT id_zone, id_zone_parent, nom, type_zone, code_postal,
               description,
               ST_AsText(limites_geographiques, 'axis-order=long-lat') AS limites_wkt
          FROM zone_geographique
        """;

    public JdbcZoneGeographiqueDAO() {
        super();
    }

    public JdbcZoneGeographiqueDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<ZoneGeographique> findById(long id) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SELECT_COLUMNS + " WHERE id_zone = ?")) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapZone(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<ZoneGeographique> findChildren(long parentZoneId) throws SQLException {
        return withConnection(connection -> {
            String sql = SELECT_COLUMNS + """
                 WHERE id_zone_parent = ?
                 ORDER BY nom, id_zone
                """;
            List<ZoneGeographique> zones = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, parentZoneId);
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
    public Optional<ZoneGeographique> findContainingPoint(
            BigDecimal latitude, BigDecimal longitude
    ) throws SQLException {
        validateCoordinates(latitude, longitude);

        return withConnection(connection -> {
            String sql = SELECT_COLUMNS + """
                 WHERE limites_geographiques IS NOT NULL
                   AND ST_Contains(
                       limites_geographiques,
                       ST_GeomFromText(
                           CONCAT('POINT(', ?, ' ', ?, ')'),
                           4326,
                           'axis-order=long-lat'
                       )
                   )
                 ORDER BY ST_Area(limites_geographiques), id_zone
                 LIMIT 1
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBigDecimal(1, longitude);
                statement.setBigDecimal(2, latitude);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapZone(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public boolean contientPoint(long zoneId, BigDecimal latitude, BigDecimal longitude) throws SQLException {
        if (zoneId <= 0) throw new IllegalArgumentException("Identifiant de zone invalide.");
        validateCoordinates(latitude, longitude);
        return withConnection(connection -> {
            String sql = """
                SELECT 1
                  FROM zone_geographique
                 WHERE id_zone = ?
                   AND limites_geographiques IS NOT NULL
                   AND ST_Contains(
                       limites_geographiques,
                       ST_GeomFromText(
                           CONCAT('POINT(', ?, ' ', ?, ')'),
                           4326,
                           'axis-order=long-lat'
                       )
                   )
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, zoneId);
                statement.setBigDecimal(2, longitude);
                statement.setBigDecimal(3, latitude);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    @Override
    public long insert(ZoneGeographique zone) throws SQLException {
        validateZone(zone);
        return withConnection(connection -> {
            String sql = """
                INSERT INTO zone_geographique
                    (id_zone_parent, nom, type_zone, code_postal, description, limites_geographiques)
                VALUES (?, ?, ?, ?, ?, ST_GeomFromText(?, 4326, 'axis-order=long-lat'))
                """;
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                setParentId(statement, 1, zone);
                statement.setString(2, zone.getNom());
                statement.setString(3, zone.getTypeZone().name());
                setNullableString(statement, 4, zone.getCodePostal());
                setNullableString(statement, 5, zone.getDescription());
                setNullableString(statement, 6, zone.getLimitesGeographiques());

                if (statement.executeUpdate() != 1) {
                    throw new SQLException("L'insertion de la zone géographique a échoué.");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL n'a retourné aucun identifiant de zone.");
                    }
                    long id = keys.getLong(1);
                    zone.setId(id);
                    return id;
                }
            }
        });
    }

    @Override
    public void update(ZoneGeographique zone) throws SQLException {
        validateZone(zone);
        withConnection(connection -> {
            String sql = """
                UPDATE zone_geographique
                   SET id_zone_parent = ?, nom = ?, type_zone = ?,
                       code_postal = ?, description = ?,
                       limites_geographiques =
                           ST_GeomFromText(?, 4326, 'axis-order=long-lat')
                 WHERE id_zone = ?
                """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                setParentId(statement, 1, zone);
                statement.setString(2, zone.getNom());
                statement.setString(3, zone.getTypeZone().name());
                setNullableString(statement, 4, zone.getCodePostal());
                setNullableString(statement, 5, zone.getDescription());
                setNullableString(statement, 6, zone.getLimitesGeographiques());
                statement.setLong(7, zone.getId());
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

    private static void validateZone(ZoneGeographique zone) {
        if (zone == null || zone.getNom() == null || zone.getNom().trim().isEmpty()
                || zone.getTypeZone() == null) {
            throw new IllegalArgumentException("La zone, son nom et son type sont obligatoires.");
        }
        if (zone.getParent() != null && zone.getParent().getId() == zone.getId()
                && zone.getId() != 0) {
            throw new IllegalArgumentException("Une zone ne peut pas être son propre parent.");
        }
    }

    private static void validateCoordinates(BigDecimal latitude, BigDecimal longitude) {
        if (latitude == null || longitude == null
                || latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0
                || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new IllegalArgumentException("Coordonnées WGS 84 invalides.");
        }
    }

    private static void setParentId(
            PreparedStatement statement, int index, ZoneGeographique zone
    ) throws SQLException {
        if (zone.getParent() == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, zone.getParent().getId());
        }
    }

    private static void setNullableString(
            PreparedStatement statement, int index, String value
    ) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
