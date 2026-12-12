package model.signalement;

import model.utilisateur.*;

import java.time.LocalDateTime;

/**
 * Représente Confirmation, un élément du modèle métier de CiviTrack.
 */
public class Confirmation {
    private long id;
    private LocalDateTime dateConfirmation;
    private String commentaire;
    private boolean active;
    private Signalement signalement;
    private Citoyen citoyen;

    public Confirmation() {
        this.dateConfirmation = LocalDateTime.now();
        this.active = true;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public LocalDateTime getDateConfirmation() {
        return dateConfirmation;
    }

    public void setDateConfirmation(LocalDateTime dateConfirmation) {
        this.dateConfirmation = dateConfirmation;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Signalement getSignalement() {
        return signalement;
    }

    public void setSignalement(Signalement signalement) {
        this.signalement = signalement;
    }

    public Citoyen getCitoyen() {
        return citoyen;
    }

    public void setCitoyen(Citoyen citoyen) {
        this.citoyen = citoyen;
    }

    // Exécute cette opération métier de la classe.
    public void activer() {
        this.active = true;
    }

    // Exécute cette opération métier de la classe.
    public void desactiver() {
        this.active = false;
    }
}
