package dao.interfaces;

import model.signalement.HistoriqueStatut;

import java.sql.SQLException;
import java.util.List;

/**
 * Contrat de persistance de l'historique des changements de statut.
 * Les implémentations transactionnelles partagent la Connection fournie
 * par le Service et ne la ferment pas.
 */
public interface HistoriqueStatutDAO {

    /**
     * Retourne l'historique d'un signalement dans l'ordre chronologique
     * croissant (date_modification, puis id_historique pour départager
     * plusieurs événements ayant le même horodatage).
     */
    List<HistoriqueStatut> findBySignalementId(long signalementId) throws SQLException;

    /**
     * Insère un événement d'historique.
     *
     * Le signalement et le nouveau statut sont obligatoires.
     * L'ancien statut et l'acteur peuvent être null, notamment pour
     * l'historique initial d'un signalement ou une action anonyme.
     *
     * Cette méthode ne démarre ni ne valide sa propre transaction :
     * le Service l'exécute dans la même transaction que l'opération
     * Signalement correspondante.
     *
     * @return identifiant SQL généré
     */
    long insert(HistoriqueStatut historique) throws SQLException;
}
