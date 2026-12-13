package dao.interfaces;

import model.signalement.HistoriqueStatut;

import java.sql.SQLException;
import java.util.List;

/** Contrat de persistance de l'historique des changements de statut. */
public interface HistoriqueStatutDAO {

    List<HistoriqueStatut> findBySignalementId(long signalementId) throws SQLException;

    long insert(HistoriqueStatut historique) throws SQLException;
}
