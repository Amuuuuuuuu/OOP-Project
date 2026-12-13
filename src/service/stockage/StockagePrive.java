package service.stockage;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

/**
 * Port du stockage privé des fichiers.
 *
 * L'implémentation concrète devra garantir : manifeste créé avant copie,
 * clés générées côté serveur, promotion atomique/idempotente et nettoyage
 * prudent. Aucun chemin disque absolu n'est exposé aux Services métier.
 */
public interface StockagePrive {

    /**
     * Crée le manifeste initial puis copie les flux vers l'espace temporaire.
     * L'implémentation prend en charge le cycle de vie des flux entrants.
     */
    ManifesteFichier preparer(
            UUID idOperation,
            UUID idTentative,
            String proprietaire,
            List<FichierEntrant> fichiers) throws IOException;

    /** Tente d'obtenir le verrou exclusif local de la tentative jusqu'à close(). */
    java.util.Optional<VerrouTentative> essayerVerrouillerTentative(UUID idTentative) throws IOException;

    /** Identifiants des manifestes persistés, sans charger ni modifier leur contenu. */
    List<UUID> listerTentatives() throws IOException;

    /** Relit un manifeste existant sous le verrou local de sa tentative. */
    ManifesteFichier lireManifeste(UUID idTentative) throws IOException;

    /**
     * Réconcilie une tentative après lecture primaire des métadonnées SQL.
     * Une correspondance exacte promeut les fichiers manquants et finalise.
     * Une absence totale de référence autorise le nettoyage de cette tentative.
     * Toute correspondance partielle ou ambiguë doit être conservée.
     */
    void reconcilierApresLecturePrimaire(UUID idTentative, List<String> cheminsEnBase,
                                          List<String> cheminsReferencesExternes) throws IOException;

    /** Ouvre en lecture un fichier final après validation stricte de sa clé privée. */
    InputStream ouvrirFichierFinal(String cleFinale) throws IOException;

    /** Intervalle recommandé entre deux renouvellements du heartbeat. */
    java.time.Duration intervalleHeartbeat();

    /** Renouvelle heartbeat et lease d'une tentative encore détenue. */
    ManifesteFichier renouvelerLease(UUID idTentative) throws IOException;

    /** Relit le manifeste et confirme que la lease est active. */
    ManifesteFichier verifierLease(UUID idTentative) throws IOException;

    /** Vérifie que la lease est active et que ce processus détient le verrou exclusif de tentative. */
    ManifesteFichier verifierLeaseEtVerrou(UUID idTentative) throws IOException;

    /** Déplace les fichiers temporaires vers leurs clés finales, de façon atomique et idempotente. */
    ManifesteFichier promouvoir(UUID idTentative) throws IOException;

    /** Marque COMMIT_INCERTAIN avant de libérer le verrou MySQL de la tentative. */
    ManifesteFichier marquerCommitIncertain(UUID idTentative) throws IOException;

    /** Nettoie les fichiers temporaires et finaux de la tentative, puis son manifeste si confirmé. */
    void abandonner(UUID idTentative) throws IOException;

    /**
     * Supprime une clé finale isolée après confirmation du COMMIT de suppression
     * des métadonnées. La clé doit provenir du DAO, jamais du client.
     */
    void supprimerFichierFinal(String cleFinale) throws IOException;

    /** Finalise une opération confirmée en supprimant temporaires et manifeste. */
    void finaliser(UUID idTentative) throws IOException;

    /**
     * Résout COMMIT_INCERTAIN uniquement après vérification du résultat en base.
     * true conserve les fichiers finaux ; false supprime les fichiers de la tentative.
     */
    void reconcilierCommitIncertain(UUID idTentative, boolean commitConfirme) throws IOException;
}
