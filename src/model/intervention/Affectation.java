package model.intervention;

import model.signalement.Signalement;
import model.utilisateur.Administrateur;

import java.time.LocalDateTime;
import java.util.ArrayList;

/** Affectation d'un signalement à un service. */
public class Affectation {
    private long id;
    private LocalDateTime dateAffectation = LocalDateTime.now();
    private LocalDateTime dateFin;
    private String commentaire;
    private Signalement signalement;
    private Service service;
    private Administrateur createur;
    private ArrayList<Intervention> interventions = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public LocalDateTime getDateAffectation() { return dateAffectation; }
    public void setDateAffectation(LocalDateTime dateAffectation) { this.dateAffectation = dateAffectation; }
    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    public Signalement getSignalement() { return signalement; }
    public void setSignalement(Signalement signalement) { this.signalement = signalement; }
    public Service getService() { return service; }
    public void setService(Service service) { this.service = service; }
    public Administrateur getCreateur() { return createur; }
    public void setCreateur(Administrateur createur) { this.createur = createur; }
    public ArrayList<Intervention> getInterventions() { return new ArrayList<>(interventions); }
    public void setInterventions(ArrayList<Intervention> interventions) { this.interventions = interventions == null ? new ArrayList<>() : new ArrayList<>(interventions); }

    public void modifierCommentaire(String commentaire) { this.commentaire = commentaire; }

    public void cloturerAffectation(LocalDateTime date) {
        if (date == null) throw new IllegalArgumentException("La date de clôture est obligatoire.");
        if (!estActive()) throw new IllegalStateException("Cette affectation est déjà clôturée.");
        if (dateAffectation != null && date.isBefore(dateAffectation))
            throw new IllegalArgumentException("La clôture ne peut pas précéder la date d'affectation.");
        dateFin = date;
    }

    public boolean estActive() { return dateFin == null; }
}
