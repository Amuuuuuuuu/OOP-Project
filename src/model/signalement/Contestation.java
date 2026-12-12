package model.signalement;

import model.enums.*;
import model.utilisateur.*;

import java.time.LocalDateTime;

/**
 * Représente Contestation, un élément du modèle métier de CiviTrack.
 */
public class Contestation {
    private int id;
    private String motif;
    private LocalDateTime dateCreation;
    private StatutContestation statutContestation;
    private String decisionAdmin;
    private LocalDateTime dateDecision;
    private Signalement signalement;
    private Citoyen citoyen;

    public Contestation() {
        this.dateCreation = LocalDateTime.now();
        this.statutContestation = StatutContestation.EN_ATTENTE;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public StatutContestation getStatutContestation() {
        return statutContestation;
    }

    public void setStatutContestation(StatutContestation statutContestation) {
        this.statutContestation = statutContestation;
    }

    public String getDecisionAdmin() {
        return decisionAdmin;
    }

    public void setDecisionAdmin(String decisionAdmin) {
        this.decisionAdmin = decisionAdmin;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(LocalDateTime dateDecision) {
        this.dateDecision = dateDecision;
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
    public boolean estEnAttente() {
        return statutContestation == StatutContestation.EN_ATTENTE;
    }

    // Exécute cette opération métier de la classe.
    public boolean estTraitee() {
        return !estEnAttente();
    }

    // Exécute cette opération métier de la classe.
    public void accepter(String decision) {
        traiter(StatutContestation.ACCEPTEE, decision);
    }

    // Refuse la validation de l’objet.
    public void rejeter(String decision) {
        traiter(StatutContestation.REJETEE, decision);
    }

    private void traiter(StatutContestation nouveauStatut, String decision) {
        if (!estEnAttente()) {
            throw new IllegalStateException("Contestation déjà traitée");
        }
        this.statutContestation = nouveauStatut;
        this.decisionAdmin = decision;
        this.dateDecision = LocalDateTime.now();
    }
}
