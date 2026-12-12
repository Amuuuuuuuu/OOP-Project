package model.intervention;

import model.enums.*;
import model.notification.*;
import model.signalement.*;
import model.utilisateur.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Représente Intervention, un élément du modèle métier de CiviTrack.
 */
public class Intervention {
    private int id;
    private LocalDateTime dateProgrammation;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private LocalDateTime dateAnnulation;
    private String motifAnnulation;
    private int dureeEstimee;
    private String nomEquipe;
    private StatutIntervention statut;
    private String descriptionTravaux;
    private String observation;
    private Affectation affectation;
    private Agent responsable;
    private ArrayList<PieceJointe> piecesJointes = new ArrayList<>();
    private ArrayList<Notification> notifications = new ArrayList<>();

    public Intervention() {
        this.statut = StatutIntervention.PLANIFIEE;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getDateProgrammation() {
        return dateProgrammation;
    }

    public void setDateProgrammation(LocalDateTime dateProgrammation) {
        this.dateProgrammation = dateProgrammation;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
    }

    public LocalDateTime getDateAnnulation() {
        return dateAnnulation;
    }

    public void setDateAnnulation(LocalDateTime dateAnnulation) {
        this.dateAnnulation = dateAnnulation;
    }

    public String getMotifAnnulation() {
        return motifAnnulation;
    }

    public void setMotifAnnulation(String motifAnnulation) {
        this.motifAnnulation = motifAnnulation;
    }

    public int getDureeEstimee() {
        return dureeEstimee;
    }

    public void setDureeEstimee(int dureeEstimee) {
        this.dureeEstimee = dureeEstimee;
    }

    public String getNomEquipe() {
        return nomEquipe;
    }

    public void setNomEquipe(String nomEquipe) {
        this.nomEquipe = nomEquipe;
    }

    public StatutIntervention getStatut() {
        return statut;
    }

    public void setStatut(StatutIntervention statut) {
        this.statut = statut;
    }

    public String getDescriptionTravaux() {
        return descriptionTravaux;
    }

    public void setDescriptionTravaux(String descriptionTravaux) {
        this.descriptionTravaux = descriptionTravaux;
    }

    public String getObservation() {
        return observation;
    }

    public void setObservation(String observation) {
        this.observation = observation;
    }

    public Affectation getAffectation() {
        return affectation;
    }

    public void setAffectation(Affectation affectation) {
        this.affectation = affectation;
    }

    public Agent getResponsable() {
        return responsable;
    }

    public void setResponsable(Agent responsable) {
        this.responsable = responsable;
    }

    public ArrayList<PieceJointe> getPiecesJointes() {
        return piecesJointes;
    }

    public void setPiecesJointes(ArrayList<PieceJointe> piecesJointes) {
        this.piecesJointes = piecesJointes;
    }

    public ArrayList<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(ArrayList<Notification> notifications) {
        this.notifications = notifications;
    }

    // Démarre une intervention planifiée ou reportée.
    public void demarrerIntervention() {
        if (statut != StatutIntervention.PLANIFIEE && statut != StatutIntervention.REPORTEE) {
            throw new IllegalStateException("Cette intervention ne peut pas être démarrée.");
        }
        this.statut = StatutIntervention.EN_COURS;
        this.dateDebut = LocalDateTime.now();
    }

    // Enregistre les travaux avant la terminaison de l'intervention.
    public void enregistrerTravaux(String description, String observation) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("La description des travaux est obligatoire.");
        }
        this.descriptionTravaux = description;
        this.observation = observation;
    }

    // Termine l'intervention. Cela ne résout pas automatiquement le signalement.
    public void terminerIntervention() {
        if (statut != StatutIntervention.EN_COURS) {
            throw new IllegalStateException("Seule une intervention en cours peut être terminée.");
        }
        if (descriptionTravaux == null || descriptionTravaux.trim().isEmpty()) {
            throw new IllegalStateException("La description des travaux est obligatoire avant la terminaison.");
        }
        this.statut = StatutIntervention.TERMINEE;
        this.dateFin = LocalDateTime.now();
    }

    // Reporte la même intervention sans créer une nouvelle identité.
    public void reporterIntervention(LocalDateTime nouvelleDate) {
        if (statut != StatutIntervention.PLANIFIEE && statut != StatutIntervention.REPORTEE) {
            throw new IllegalStateException("Seule une intervention planifiée ou reportée peut être reportée.");
        }
        if (nouvelleDate == null) {
            throw new IllegalArgumentException("La nouvelle date est obligatoire.");
        }
        this.dateProgrammation = nouvelleDate;
        this.statut = StatutIntervention.REPORTEE;
    }

    // Conserve l'intervention annulée et mémorise le motif et la date.
    public void annulerIntervention(String motif) {
        if (statut == StatutIntervention.TERMINEE || statut == StatutIntervention.ANNULEE) {
            throw new IllegalStateException("Cette intervention ne peut plus être annulée.");
        }
        if (motif == null || motif.trim().isEmpty()) {
            throw new IllegalArgumentException("Le motif d'annulation est obligatoire.");
        }
        this.motifAnnulation = motif;
        this.dateAnnulation = LocalDateTime.now();
        this.statut = StatutIntervention.ANNULEE;
    }

    // Modifie la date de programmation.
    public void modifierProgrammation(LocalDateTime date) {
        this.dateProgrammation = date;
    }

    // Exécute cette opération métier de la classe.
    public Duration calculerDureeReelle() {
        if (dateDebut == null || dateFin == null) {
            return null;
        }
        return Duration.between(dateDebut, dateFin);
    }
}
