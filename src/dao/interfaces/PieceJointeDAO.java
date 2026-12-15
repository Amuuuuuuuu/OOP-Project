package dao.interfaces;

import model.signalement.PieceJointe;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistance des métadonnées des pièces jointes.
 * Le contenu binaire reste dans le stockage privé, hors de MySQL.
 */
public interface PieceJointeDAO {

    Optional<PieceJointe> findById(long pieceJointeId) throws SQLException;

    List<PieceJointe> findBySignalementId(long signalementId) throws SQLException;

    /** Chemins privés associés à toutes les métadonnées d'un signalement. */
    List<String> findStoragePathsBySignalementId(long signalementId) throws SQLException;

    /** Chemins privés associés exactement à une tentative de stockage. */
    List<String> findStoragePathsByTentativeId(UUID idTentative) throws SQLException;

    /**
     * Retourne les chemins de la liste qui sont référencés par une ligne
     * n'appartenant pas à la tentative indiquée. Les lignes historiques dont
     * id_tentative_stockage est NULL sont considérées comme références externes.
     */
    List<String> findStoragePathsReferencedOutsideTentative(
            UUID idTentative, List<String> chemins) throws SQLException;

    /**
     * Compatibilité avec les contrôles historiques par signalement.
     * Un identifiant exclu null signifie toutes les lignes.
     */
    List<String> findStoragePathsReferencedOutsideSignalement(
            Long signalementIdExclu, List<String> chemins) throws SQLException;

    List<PieceJointe> findByInterventionId(long interventionId) throws SQLException;

    long insert(PieceJointe pieceJointe) throws SQLException;

    /** Insère les métadonnées en conservant le lien vers la tentative de stockage. */
    long insert(PieceJointe pieceJointe, UUID idTentativeStockage) throws SQLException;

    boolean updateDescriptionIfAuthor(long pieceJointeId, long authorId,
                                      String description) throws SQLException;

    Optional<String> deleteAndGetStoragePath(long pieceJointeId) throws SQLException;
}
