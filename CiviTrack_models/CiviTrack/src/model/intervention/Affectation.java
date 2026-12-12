package model.intervention;

import model.signalement.*;
import model.utilisateur.*;

import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Représente Affectation, un élément du modèle métier de CiviTrack.
 */
public class Affectation {
    private int id;
    private LocalDateTime dateAffectation;
    private LocalDateTime dateFin;
    private String commentaire;
    private Signalement signalement;
    private Service service;
    private Administrateur createur;
    private ArrayList<Intervention> interventions = new ArrayList<>();

    public Affectation() {
        this.dateAffectation = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getDateAffectation() {
        return dateAffectation;
    }

    public void setDateAffectation(LocalDateTime dateAffectation) {
        this.dateAffectation = dateAffectation;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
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

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }

    public Administrateur getCreateur() {
        return createur;
    }

    public void setCreateur(Administrateur createur) {
        this.createur = createur;
    }

    public ArrayList<Intervention> getInterventions() {
        return interventions;
    }

    public void setInterventions(ArrayList<Intervention> interventions) {
        this.interventions = interventions;
    }

    // Met à jour le commentaire associé.
    public void modifierCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    // Enregistre la clôture de l’affectation.
    public void cloturerAffectation(LocalDateTime date) {
        this.dateFin = date;
    }

    // Indique si l’affectation est toujours active.
    public boolean estActive() {
        return dateFin == null;
    }
}
