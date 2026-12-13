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

    List<PieceJointe> findByInterventionId(long interventionId) throws SQLException;

    /**
     * Insère les métadonnées après validation et stockage du fichier.
     * Si une intervention est renseignée, elle doit appartenir au même
     * signalement (clé étrangère composite SQL).
     */
    long insert(PieceJointe pieceJointe) throws SQLException;

    /** Met à jour uniquement la description. */
    void updateDescription(long pieceJointeId, String description) throws SQLException;

    /**
     * Supprime les métadonnées et retourne le chemin privé précédemment stocké,
     * afin que le Service puisse supprimer le fichier physique après validation
     * de la transaction. Retourne Optional.empty() si la ligne n'existait pas.
     */
    Optional<String> deleteAndGetStoragePath(long pieceJointeId) throws SQLException;
}
