package service.stockage;

/** États persistants du cycle de vie d'une tentative de stockage. */
public enum EtatManifesteFichier {
    PREPARATION_EN_COURS,
    PREPARE,
    PROMOTION_EN_COURS,
    COMMIT_INCERTAIN
}
