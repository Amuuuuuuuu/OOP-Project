package model.signalement;

import model.enums.*;
import model.utilisateur.*;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Représente HistoriqueStatut, un élément du modèle métier de CiviTrack.
 */
public class HistoriqueStatut {
    private long id;
    private StatutSignalement ancienStatut;
    private StatutSignalement nouveauStatut;
    private LocalDateTime dateModification;
    private String commentaire;
    private Signalement signalement;
    private Utilisateur acteur;

    public HistoriqueStatut() {
        this.dateModification = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public StatutSignalement getAncienStatut() {
        return ancienStatut;
    }

    public void setAncienStatut(StatutSignalement ancienStatut) {
        this.ancienStatut = ancienStatut;
    }

    public StatutSignalement getNouveauStatut() {
        return nouveauStatut;
    }

    public void setNouveauStatut(StatutSignalement nouveauStatut) {
        this.nouveauStatut = nouveauStatut;
    }

    public LocalDateTime getDateModification() {
        return dateModification;
    }

    public void setDateModification(LocalDateTime dateModification) {
        this.dateModification = dateModification;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public Signalement getSignalement() {
        return signalement;
    }

    public void setSignalement(Signalement signalement) {
        this.signalement = signalement;
    }

    public Utilisateur getActeur() {
        return acteur;
    }

    public void setActeur(Utilisateur acteur) {
        this.acteur = acteur;
    }

    // Exécute cette opération métier de la classe.
    public Duration calculerDureeDepuisModification() {
        return Duration.between(dateModification, LocalDateTime.now());
    }
}
