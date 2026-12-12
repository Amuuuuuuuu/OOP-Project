package model.enums;

/**
 * Énumération des valeurs possibles pour cette caractéristique du projet.
 */
public enum StatutSignalement {
    EN_ATTENTE_VALIDATION,
    VALIDE,
    AFFECTE_AU_SERVICE_COMPETENT,
    INTERVENTION_PROGRAMMEE,
    EN_COURS_INTERVENTION,
    RESOLU,
    REJETE,
    DOUBLON
}
