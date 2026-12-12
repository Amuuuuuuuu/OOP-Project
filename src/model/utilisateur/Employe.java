package model.utilisateur;

import model.intervention.Service;
import java.time.LocalDate;

/**
 * Classe abstraite qui regroupe les informations communes aux employés.
 */
public abstract class Employe extends Utilisateur {
    private String matricule;
    private String fonction;
    private LocalDate dateRecrutement;
    private Service service;

    protected Employe() {
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getFonction() {
        return fonction;
    }

    public void setFonction(String fonction) {
        this.fonction = fonction;
    }

    public LocalDate getDateRecrutement() {
        return dateRecrutement;
    }

    public void setDateRecrutement(LocalDate dateRecrutement) {
        this.dateRecrutement = dateRecrutement;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }
}
