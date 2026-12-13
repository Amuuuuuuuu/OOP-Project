package dao.interfaces;

import model.signalement.PieceJointe;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Persistance des métadonnées des pièces jointes.
 * Le contenu binaire reste dans le stockage privé, hors de MySQL.
 */
public interface PieceJointeDAO {

    Optional<PieceJointe> findById(long pieceJointeId) throws SQLException;

    List<PieceJointe> findBySignalementId(long signalementId) throws SQLException;

    /** Chemins privés associés à toutes les métadonnées d'un signalement. */
    List<String> findStoragePathsBySignalementId(long signalementId) throws SQLException;

    /**
     * Retourne les chemins parmi la liste fournie qui sont référencés par une
     * autre ligne PieceJointe. Un identifiant exclu null signifie toutes les lignes.
     */
    List<String> findStoragePathsReferencedOutsideSignalement(
            Long signalementIdExclu, List<String> chemins) throws SQLException;

    List<PieceJointe> findByInterventionId(long interventionId) throws SQLException;

    /**
     * Insère les métadonnées après validation et stockage du fichier.
     * Si une intervention est renseignée, elle doit appartenir au même
     * signalement (clé étrangère composite SQL).
     */
    long insert(PieceJointe pieceJointe) throws SQLException;

    /**
     * Met à jour la description uniquement si l'utilisateur est l'auteur.
     * L'UPDATE est conditionné par l'identifiant de l'auteur. Si MySQL indique
     * zéro ligne modifiée, une lecture ciblée distingue une description déjà
     * identique d'une ligne absente ou appartenant à un autre auteur.
     *
     * @return true si la pièce jointe appartient à cet auteur et reste présente.
     */
    boolean updateDescriptionIfAuthor(long pieceJointeId, long authorId,
                                      String description) throws SQLException;

    /**
     * Supprime les métadonnées et retourne le chemin privé précédemment stocké,
     * afin que le Service puisse supprimer le fichier physique après validation
     * de la transaction. Retourne Optional.empty() si la ligne n'existait pas.
     */
    Optional<String> deleteAndGetStoragePath(long pieceJointeId) throws SQLException;
}
