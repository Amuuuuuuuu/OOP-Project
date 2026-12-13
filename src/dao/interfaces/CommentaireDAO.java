package dao.interfaces;

import model.signalement.Commentaire;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Persistance des commentaires publiés sur les signalements. */
public interface CommentaireDAO {

    Optional<Commentaire> findById(long commentaireId) throws SQLException;

    List<Commentaire> findBySignalementId(long signalementId) throws SQLException;

    List<Commentaire> findByAuteurId(long utilisateurId) throws SQLException;

    /** L'auteur et le signalement doivent déjà exister. */
    long insert(Commentaire commentaire) throws SQLException;

    /**
     * Modifie le contenu et renseigne date_modification.
     * L'identité de l'auteur et le signalement d'origine restent immuables.
     */
    void updateContent(long commentaireId, String contenu) throws SQLException;

    void delete(long commentaireId) throws SQLException;
}
