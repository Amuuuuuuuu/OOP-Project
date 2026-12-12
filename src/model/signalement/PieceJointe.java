package model.signalement;

import model.enums.*;
import model.intervention.*;
import model.utilisateur.*;

import java.time.LocalDateTime;

/**
 * Représente PieceJointe, un élément du modèle métier de CiviTrack.
 */
public class PieceJointe {
    private long id;
    private String nomFichier;
    private String cheminFichier;
    private TypeFichier typeFichier;
    private LocalDateTime dateAjout;
    private String description;
    private CategoriePieceJointe categoriePieceJointe;
    private Signalement signalement;
    private Utilisateur auteur;
    private Intervention intervention;

    public PieceJointe() {
        this.dateAjout = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNomFichier() {
        return nomFichier;
    }

    public void setNomFichier(String nomFichier) {
        this.nomFichier = nomFichier;
    }

    public String getCheminFichier() {
        return cheminFichier;
    }

    public void setCheminFichier(String cheminFichier) {
        this.cheminFichier = cheminFichier;
    }

    public TypeFichier getTypeFichier() {
        return typeFichier;
    }

    public void setTypeFichier(TypeFichier typeFichier) {
        this.typeFichier = typeFichier;
    }

    public LocalDateTime getDateAjout() {
        return dateAjout;
    }

    public void setDateAjout(LocalDateTime dateAjout) {
        this.dateAjout = dateAjout;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CategoriePieceJointe getCategoriePieceJointe() {
        return categoriePieceJointe;
    }

    public void setCategoriePieceJointe(CategoriePieceJointe categoriePieceJointe) {
        this.categoriePieceJointe = categoriePieceJointe;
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

    public Intervention getIntervention() {
        return intervention;
    }

    public void setIntervention(Intervention intervention) {
        this.intervention = intervention;
    }

    // Exécute cette opération métier de la classe.
    public boolean estImage() {
        return typeFichier == TypeFichier.IMAGE;
    }
}
