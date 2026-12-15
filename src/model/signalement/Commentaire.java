package model.signalement;

import model.utilisateur.*;

import java.time.LocalDateTime;

/**
 * Représente Commentaire, un élément du modèle métier de CiviTrack.
 */
public class Commentaire {
    private long id;
    private String contenu;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;
    private Signalement signalement;
    private Utilisateur auteur;

    public Commentaire() {
        this.dateCreation = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        if (contenu == null || contenu.trim().isEmpty())
            throw new IllegalArgumentException("Le contenu du commentaire est obligatoire.");
        this.contenu = contenu.trim();
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDateTime getDateModification() {
        return dateModification;
    }

    public void setDateModification(LocalDateTime dateModification) {
        this.dateModification = dateModification;
    }

    public Signalement getSignalement() {
        return signalement;
    }

    public void setSignalement(Signalement signalement) {
        this.signalement = signalement;
    }

    public Utilisateur getAuteur() {
        return auteur;
    }

    public void setAuteur(Utilisateur auteur) {
        this.auteur = auteur;
    }

    // Exécute cette opération métier de la classe.
    public void modifierContenu(String contenu) {
        setContenu(contenu);
        this.dateModification = LocalDateTime.now();
    }
}
