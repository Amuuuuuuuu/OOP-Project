package model.intervention;

import model.enums.StatutIntervention;
import model.notification.Notification;
import model.signalement.PieceJointe;
import model.utilisateur.Agent;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;

/** Entité métier représentant une intervention affectée à un service. */
public class Intervention {
    private long id;
    private LocalDateTime dateProgrammation;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private LocalDateTime dateAnnulation;
    private String motifAnnulation;
    private int dureeEstimee;
    private String nomEquipe;
    private StatutIntervention statut = StatutIntervention.PLANIFIEE;
    private String descriptionTravaux;
    private String observation;
    private Affectation affectation;
    private Agent responsable;
    private ArrayList<PieceJointe> piecesJointes = new ArrayList<>();
    private ArrayList<Notification> notifications = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public LocalDateTime getDateProgrammation() { return dateProgrammation; }
    public void setDateProgrammation(LocalDateTime dateProgrammation) { this.dateProgrammation = dateProgrammation; }
    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }
    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }
    public LocalDateTime getDateAnnulation() { return dateAnnulation; }
    public void setDateAnnulation(LocalDateTime dateAnnulation) { this.dateAnnulation = dateAnnulation; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public void setMotifAnnulation(String motifAnnulation) { this.motifAnnulation = motifAnnulation; }
    public int getDureeEstimee() { return dureeEstimee; }
    public void setDureeEstimee(int dureeEstimee) {
        if (dureeEstimee <= 0) throw new IllegalArgumentException("La durée estimée doit être strictement positive.");
        this.dureeEstimee = dureeEstimee;
    }
    public String getNomEquipe() { return nomEquipe; }
    public void setNomEquipe(String nomEquipe) { this.nomEquipe = nomEquipe; }
    public StatutIntervention getStatut() { return statut; }

    /** Réservé à l'hydratation par la couche de persistance. */
    public void setStatut(StatutIntervention statut) {
        if (statut == null) throw new IllegalArgumentException("Le statut est obligatoire.");
        this.statut = statut;
    }

    public String getDescriptionTravaux() { return descriptionTravaux; }
    public void setDescriptionTravaux(String descriptionTravaux) { this.descriptionTravaux = descriptionTravaux; }
    public String getObservation() { return observation; }
    public void setObservation(String observation) { this.observation = observation; }
    public Affectation getAffectation() { return affectation; }
    public void setAffectation(Affectation affectation) { this.affectation = affectation; }
    public Agent getResponsable() { return responsable; }
    public void setResponsable(Agent responsable) { this.responsable = responsable; }
    public ArrayList<PieceJointe> getPiecesJointes() { return new ArrayList<>(piecesJointes); }
    public void setPiecesJointes(ArrayList<PieceJointe> piecesJointes) { this.piecesJointes = piecesJointes == null ? new ArrayList<>() : new ArrayList<>(piecesJointes); }
    public ArrayList<Notification> getNotifications() { return new ArrayList<>(notifications); }
    public void setNotifications(ArrayList<Notification> notifications) { this.notifications = notifications == null ? new ArrayList<>() : new ArrayList<>(notifications); }

    public void demarrerIntervention() {
        if (statut != StatutIntervention.PLANIFIEE && statut != StatutIntervention.REPORTEE)
            throw new IllegalStateException("Seule une intervention planifiée ou reportée peut démarrer.");
        if (dateDebut != null) throw new IllegalStateException("Cette intervention possède déjà une date de début.");
        statut = StatutIntervention.EN_COURS;
        dateDebut = LocalDateTime.now();
    }

    /** Les travaux ne peuvent être consignés que pendant l'exécution. */
    public void enregistrerTravaux(String description, String observation) {
        if (statut != StatutIntervention.EN_COURS)
            throw new IllegalStateException("Les travaux ne peuvent être enregistrés que pendant une intervention en cours.");
        if (description == null || description.trim().isEmpty())
            throw new IllegalArgumentException("La description des travaux est obligatoire.");
        descriptionTravaux = description.trim();
        this.observation = observation;
    }

    public void terminerIntervention() {
        if (statut != StatutIntervention.EN_COURS)
            throw new IllegalStateException("Seule une intervention en cours peut être terminée.");
        if (descriptionTravaux == null || descriptionTravaux.trim().isEmpty())
            throw new IllegalStateException("La description des travaux est obligatoire avant la terminaison.");
        statut = StatutIntervention.TERMINEE;
        dateFin = LocalDateTime.now();
    }

    public void reporterIntervention(LocalDateTime nouvelleDate) {
        if (statut != StatutIntervention.PLANIFIEE && statut != StatutIntervention.REPORTEE)
            throw new IllegalStateException("Seule une intervention planifiée ou reportée peut être reportée.");
        if (nouvelleDate == null) throw new IllegalArgumentException("La nouvelle date est obligatoire.");
        dateProgrammation = nouvelleDate;
        statut = StatutIntervention.REPORTEE;
    }

    public void annulerIntervention(String motif) {
        if (statut == StatutIntervention.TERMINEE || statut == StatutIntervention.ANNULEE)
            throw new IllegalStateException("Cette intervention ne peut plus être annulée.");
        if (motif == null || motif.trim().isEmpty())
            throw new IllegalArgumentException("Le motif d'annulation est obligatoire.");
        if (statut == StatutIntervention.EN_COURS
                && (descriptionTravaux == null || descriptionTravaux.trim().isEmpty()))
            throw new IllegalStateException("Consignez les travaux partiels avant d'annuler une intervention en cours.");
        motifAnnulation = motif.trim();
        dateAnnulation = LocalDateTime.now();
        statut = StatutIntervention.ANNULEE;
    }

    public void modifierProgrammation(LocalDateTime date) {
        if (statut != StatutIntervention.PLANIFIEE && statut != StatutIntervention.REPORTEE)
            throw new IllegalStateException("La programmation ne peut être modifiée que pour une intervention planifiée ou reportée.");
        if (date == null) throw new IllegalArgumentException("La date de programmation est obligatoire.");
        dateProgrammation = date;
    }

    public Duration calculerDureeReelle() {
        if (dateDebut == null || dateFin == null) return null;
        return Duration.between(dateDebut, dateFin);
    }
}
