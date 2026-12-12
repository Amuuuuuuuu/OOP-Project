package model.signalement;

import model.enums.StatutContestation;
import model.utilisateur.Citoyen;

import java.time.LocalDateTime;

/** Contestation déposée par un citoyen au sujet d'un signalement résolu. */
public class Contestation {
    private long id;
    private String motif;
    private LocalDateTime dateCreation = LocalDateTime.now();
    private StatutContestation statutContestation = StatutContestation.EN_ATTENTE;
    private String decisionAdmin;
    private LocalDateTime dateDecision;
    private Signalement signalement;
    private Citoyen citoyen;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public StatutContestation getStatutContestation() { return statutContestation; }

    /** Réservé à l'hydratation par la couche de persistance. */
    public void setStatutContestation(StatutContestation statutContestation) {
        if (statutContestation == null) throw new IllegalArgumentException("Le statut est obligatoire.");
        this.statutContestation = statutContestation;
    }

    public String getDecisionAdmin() { return decisionAdmin; }
    public void setDecisionAdmin(String decisionAdmin) { this.decisionAdmin = decisionAdmin; }
    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }
    public Signalement getSignalement() { return signalement; }
    public void setSignalement(Signalement signalement) { this.signalement = signalement; }
    public Citoyen getCitoyen() { return citoyen; }
    public void setCitoyen(Citoyen citoyen) { this.citoyen = citoyen; }

    public boolean estEnAttente() { return statutContestation == StatutContestation.EN_ATTENTE; }
    public boolean estTraitee() { return !estEnAttente(); }
    public void accepter(String decision) { traiter(StatutContestation.ACCEPTEE, decision); }
    public void rejeter(String decision) { traiter(StatutContestation.REJETEE, decision); }

    private void traiter(StatutContestation nouveauStatut, String decision) {
        if (!estEnAttente()) throw new IllegalStateException("Cette contestation a déjà été traitée.");
        if (decision == null || decision.trim().isEmpty())
            throw new IllegalArgumentException("La décision de l'administrateur est obligatoire.");
        statutContestation = nouveauStatut;
        decisionAdmin = decision.trim();
        dateDecision = LocalDateTime.now();
    }
}
