package model.intervention;

import model.geographie.*;
import model.utilisateur.*;

import java.util.ArrayList;

/**
 * Représente Service, un élément du modèle métier de CiviTrack.
 */
public class Service {
    private long id;
    private String nom;
    private String description;
    private String email;
    private String telephone;
    private boolean actif;
    private ArrayList<Affectation> affectations = new ArrayList<>();
    private ArrayList<Employe> employes = new ArrayList<>();
    private ArrayList<CompetenceService> competences = new ArrayList<>();
    private ArrayList<ZoneGeographique> zonesCouvertes = new ArrayList<>();

    public Service() {
        this.actif = true;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public ArrayList<Affectation> getAffectations() {
        return affectations;
    }

    public void setAffectations(ArrayList<Affectation> affectations) {
        this.affectations = affectations;
    }

    public ArrayList<Employe> getEmployes() {
        return employes;
    }

    public void setEmployes(ArrayList<Employe> employes) {
        this.employes = employes;
    }

    public ArrayList<CompetenceService> getCompetences() {
        return competences;
    }

    public void setCompetences(ArrayList<CompetenceService> competences) {
        this.competences = competences;
    }

    public ArrayList<ZoneGeographique> getZonesCouvertes() {
        return zonesCouvertes;
    }

    public void setZonesCouvertes(ArrayList<ZoneGeographique> zonesCouvertes) {
        this.zonesCouvertes = zonesCouvertes;
    }

    // Met à jour les informations descriptives de la zone.
    public void modifierInformations(String nom, String description, String email, String telephone) {
        this.nom = nom;
        this.description = description;
        this.email = email;
        this.telephone = telephone;
    }

    // Exécute cette opération métier de la classe.
    public void activerService() {
        this.actif = true;
    }

    // Exécute cette opération métier de la classe.
    public void desactiverService() {
        this.actif = false;
    }
}
