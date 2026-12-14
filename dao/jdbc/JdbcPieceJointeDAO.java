package dao.jdbc;

import dao.interfaces.PieceJointeDAO;
import model.enums.CategoriePieceJointe;
import model.enums.TypeFichier;
import model.intervention.Intervention;
import model.signalement.PieceJointe;
import model.signalement.Signalement;
import model.utilisateur.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémentation JDBC des métadonnées des pièces jointes. */
public class JdbcPieceJointeDAO extends JdbcDaoSupport implements PieceJointeDAO {

    private static final String SELECT = """
        SELECT id_piece_jointe, id_signalement, id_intervention, id_auteur,
               nom_fichier, chemin_fichier, type_fichier, date_ajout,
               description, categorie_piece_jointe
          FROM piece_jointe
        """;

    public JdbcPieceJointeDAO() {
        super();
    }

    public JdbcPieceJointeDAO(Connection connection) {
        super(connection);
    }

    private PieceJointe map(ResultSet rs) throws SQLException {
        PieceJointe piece = new PieceJointe();
        piece.setId(rs.getLong("id_piece_jointe"));
        piece.setNomFichier(rs.getString("nom_fichier"));
        piece.setCheminFichier(rs.getString("chemin_fichier"));
        piece.setTypeFichier(TypeFichier.valueOf(rs.getString("type_fichier")));
        piece.setDateAjout(rs.getObject("date_ajout", java.time.LocalDateTime.class));
        piece.setDescription(rs.getString("description"));
        piece.setCategoriePieceJointe(
                CategoriePieceJointe.valueOf(rs.getString("categorie_piece_jointe")));

        Signalement signalement = new Signalement();
        signalement.setId(rs.getLong("id_signalement"));
        piece.setSignalement(signalement);

        long interventionId = rs.getLong("id_intervention");
        if (!rs.wasNull()) {
            Intervention intervention = new Intervention();
            intervention.setId(interventionId);
            piece.setIntervention(intervention);
        }

        long authorId = rs.getLong("id_auteur");
        if (!rs.wasNull()) {
            Utilisateur author = new HydratedUtilisateur();
            author.setId(authorId);
            piece.setAuteur(author);
        }
        return piece;
    }

    @Override
    public Optional<PieceJointe> findById(long id) throws SQLException {
        return findOne("WHERE id_piece_jointe = ?", id);
    }

    @Override
    public List<PieceJointe> findBySignalementId(long id) throws SQLException {
        return findMany("WHERE id_signalement = ? ORDER BY date_ajout, id_piece_jointe", id);
    }

    @Override
    public List<String> findStoragePathsBySignalementId(long signalementId) throws SQLException {
        if (signalementId <= 0) {
            throw new IllegalArgumentException("Identifiant de signalement invalide.");
        }
        return withConnection(connection -> {
            List<String> paths = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT chemin_fichier FROM piece_jointe WHERE id_signalement = ? "
                            + "ORDER BY id_piece_jointe")) {
                statement.setLong(1, signalementId);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        String path = rs.getString(1);
                        if (path == null || path.isBlank()) {
                            throw new SQLException("Chemin de pièce jointe vide en base.");
                        }
                        paths.add(path);
                    }
                }
            }
            return List.copyOf(paths);
        });
    }

    @Override
    public List<String> findStoragePathsByTentativeId(UUID idTentative) throws SQLException {
        if (idTentative == null) throw new IllegalArgumentException("La tentative de stockage est obligatoire.");
        return withConnection(connection -> {
            List<String> paths = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT chemin_fichier FROM piece_jointe WHERE id_tentative_stockage = ? "
                            + "ORDER BY id_piece_jointe")) {
                statement.setString(1, idTentative.toString());
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        String path = rs.getString(1);
                        if (path == null || path.isBlank()) {
                            throw new SQLException("Chemin de pièce jointe vide en base.");
                        }
                        paths.add(path);
                    }
                }
            }
            return List.copyOf(paths);
        });
    }

    @Override
    public List<String> findStoragePathsReferencedOutsideTentative(
            UUID idTentative, List<String> chemins) throws SQLException {
        if (idTentative == null) throw new IllegalArgumentException("La tentative de stockage est obligatoire.");
        if (chemins == null) throw new IllegalArgumentException("La liste de chemins est obligatoire.");
        if (chemins.isEmpty()) return List.of();
        if (chemins.stream().anyMatch(path -> path == null || path.isBlank())) {
            throw new IllegalArgumentException("Un chemin de stockage est vide.");
        }
        return withConnection(connection -> {
            String placeholders = String.join(",", java.util.Collections.nCopies(chemins.size(), "?"));
            String sql = "SELECT chemin_fichier FROM piece_jointe WHERE chemin_fichier IN ("
                    + placeholders + ") GROUP BY chemin_fichier "
                    + "HAVING SUM(CASE WHEN id_tentative_stockage IS NULL "
                    + "OR id_tentative_stockage <> ? THEN 1 ELSE 0 END) > 0";
            List<String> references = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (String chemin : chemins) statement.setString(index++, chemin);
                statement.setString(index, idTentative.toString());
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) references.add(rs.getString(1));
                }
            }
            return List.copyOf(references);
        });
    }

    @Override
    public List<String> findStoragePathsReferencedOutsideSignalement(
            Long signalementIdExclu, List<String> chemins) throws SQLException {
        if (chemins == null) throw new IllegalArgumentException("La liste de chemins est obligatoire.");
        if (chemins.isEmpty()) return List.of();
        if (chemins.stream().anyMatch(path -> path == null || path.isBlank())) {
            throw new IllegalArgumentException("Un chemin de stockage est vide.");
        }
        return withConnection(connection -> {
            String placeholders = String.join(",", java.util.Collections.nCopies(chemins.size(), "?"));
            String sql = "SELECT chemin_fichier FROM piece_jointe WHERE chemin_fichier IN ("
                    + placeholders + ") GROUP BY chemin_fichier HAVING COUNT(*) > "
                    + (signalementIdExclu == null ? "0" : "1");
            if (signalementIdExclu != null) {
                sql += " OR SUM(CASE WHEN id_signalement <> ? THEN 1 ELSE 0 END) > 0";
            }
            List<String> references = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (String chemin : chemins) statement.setString(index++, chemin);
                if (signalementIdExclu != null) statement.setLong(index, signalementIdExclu);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) references.add(rs.getString(1));
                }
            }
            return List.copyOf(references);
        });
    }

    @Override
    public List<PieceJointe> findByInterventionId(long id) throws SQLException {
        return findMany("WHERE id_intervention = ? ORDER BY date_ajout, id_piece_jointe", id);
    }

    private Optional<PieceJointe> findOne(String where, long id) throws SQLException {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(SELECT + where)) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    private List<PieceJointe> findMany(String where, long id) throws SQLException {
        return withConnection(connection -> {
            List<PieceJointe> pieces = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(SELECT + where)) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        pieces.add(map(rs));
                    }
                }
            }
            return pieces;
        });
    }

    @Override
    public long insert(PieceJointe piece) throws SQLException {
        return insert(piece, null);
    }

    @Override
    public long insert(PieceJointe piece, UUID idTentativeStockage) throws SQLException {
        if (piece == null || piece.getSignalement() == null
                || piece.getNomFichier() == null || piece.getCheminFichier() == null
                || piece.getTypeFichier() == null || piece.getCategoriePieceJointe() == null) {
            throw new IllegalArgumentException("Métadonnées de pièce jointe incomplètes.");
        }

        boolean afterIntervention =
                piece.getCategoriePieceJointe() == CategoriePieceJointe.APRES_INTERVENTION;
        if (afterIntervention != (piece.getIntervention() != null)) {
            throw new IllegalArgumentException(
                    "APRES_INTERVENTION exige une intervention; les autres catégories l'interdisent.");
        }

        return withConnection(connection -> {
            String sql = """
                INSERT INTO piece_jointe
                    (id_signalement, id_intervention, id_auteur, nom_fichier,
                     chemin_fichier, type_fichier, date_ajout, description,
                     categorie_piece_jointe, id_tentative_stockage)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, piece.getSignalement().getId());
                if (piece.getIntervention() == null) {
                    statement.setNull(2, Types.BIGINT);
                } else {
                    statement.setLong(2, piece.getIntervention().getId());
                }
                if (piece.getAuteur() == null) {
                    statement.setNull(3, Types.BIGINT);
                } else {
                    statement.setLong(3, piece.getAuteur().getId());
                }
                statement.setString(4, piece.getNomFichier());
                statement.setString(5, piece.getCheminFichier());
                statement.setString(6, piece.getTypeFichier().name());
                statement.setObject(7, piece.getDateAjout());
                statement.setString(8, piece.getDescription());
                statement.setString(9, piece.getCategoriePieceJointe().name());
                if (idTentativeStockage == null) {
                    statement.setNull(10, Types.CHAR);
                } else {
                    statement.setString(10, idTentativeStockage.toString());
                }

                if (statement.executeUpdate() != 1) {
                    throw new SQLException("L'insertion de la pièce jointe a échoué.");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("ID pièce jointe absent.");
                    }
                    long id = keys.getLong(1);
                    piece.setId(id);
                    return id;
                }
            }
        });
    }

    @Override
    public boolean updateDescriptionIfAuthor(long id, long authorId,
                                             String description) throws SQLException {
        if (id <= 0 || authorId <= 0) {
            throw new IllegalArgumentException("Identifiants de pièce jointe et d'auteur invalides.");
        }
        return withConnection(connection -> {
            String sql = "UPDATE piece_jointe SET description = ? "
                    + "WHERE id_piece_jointe = ? AND id_auteur = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, description);
                statement.setLong(2, id);
                statement.setLong(3, authorId);
                if (statement.executeUpdate() == 1) {
                    return true;
                }
            }

            // MySQL peut retourner 0 si la description est déjà identique.
            // Vérifier alors l'appartenance sans confondre "aucun changement"
            // avec "ligne absente ou auteur différent".
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM piece_jointe WHERE id_piece_jointe = ? AND id_auteur = ?")) {
                statement.setLong(1, id);
                statement.setLong(2, authorId);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    /**
     * Le verrouillage et la suppression doivent être atomiques. Si le DAO
     * possède une connexion en auto-commit, cette méthode ouvre sa transaction.
     * Avec une connexion partagée déjà transactionnelle, le Service garde
     * la responsabilité du commit/rollback.
     */
    @Override
    public Optional<String> deleteAndGetStoragePath(long id) throws SQLException {
        return withConnection(connection -> {
            boolean ownsTransaction = connection.getAutoCommit();
            if (ownsTransaction) {
                connection.setAutoCommit(false);
            }

            try {
                String storagePath;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT chemin_fichier FROM piece_jointe "
                                + "WHERE id_piece_jointe = ? FOR UPDATE")) {
                    statement.setLong(1, id);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            if (ownsTransaction) {
                                connection.commit();
                            }
                            return Optional.empty();
                        }
                        storagePath = rs.getString(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM piece_jointe WHERE id_piece_jointe = ?")) {
                    statement.setLong(1, id);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("La suppression des métadonnées a échoué.");
                    }
                }

                if (ownsTransaction) {
                    connection.commit();
                }
                return Optional.of(storagePath);
            } catch (SQLException | RuntimeException | Error exception) {
                if (ownsTransaction) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollbackException) {
                        exception.addSuppressed(rollbackException);
                    }
                }
                throw exception;
            }
            // Ne pas réactiver auto-commit : setAutoCommit(true) pourrait valider
            // une transaction si le rollback a échoué. La connexion autonome est
            // fermée par JdbcDaoSupport après cette opération.
        });
    }

    private static class HydratedUtilisateur extends Utilisateur {
    }
}
