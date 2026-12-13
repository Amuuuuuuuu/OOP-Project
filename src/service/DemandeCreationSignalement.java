package service;

import model.enums.TypeProbleme;
import model.signalement.ReponseQuestionnaire;
import service.stockage.FichierEntrant;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Données reçues du Backend pour une nouvelle déclaration.
 * Aucun identifiant citoyen n'est accepté : l'identité vient de la session.
 */
public record DemandeCreationSignalement(
        UUID idOperation,
        String titre,
        String description,
        TypeProbleme typeProbleme,
        BigDecimal latitude,
        BigDecimal longitude,
        String adresse,
        Long idZoneManuelle,
        boolean creeAnonymement,
        String codeSuivi,
        List<ReponseQuestionnaire> reponsesQuestionnaire,
        List<FichierEntrant> fichiers) {

    public DemandeCreationSignalement {
        Objects.requireNonNull(idOperation, "L'identifiant d'opération est obligatoire.");
        reponsesQuestionnaire = reponsesQuestionnaire == null ? List.of() : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(reponsesQuestionnaire));
        fichiers = fichiers == null ? List.of() : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(fichiers));
    }
}
