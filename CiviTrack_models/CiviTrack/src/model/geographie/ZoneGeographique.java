package model.geographie;

import model.enums.*;
import model.intervention.*;
import model.signalement.*;
import java.util.ArrayList;

/**
 * Représente ZoneGeographique, un élément du modèle métier de CiviTrack.
 */
public class ZoneGeographique {
    private int id;
    private String nom;
    private TypeZone typeZone;
    private String codePostal;
    private String description;
    private ZoneGeographique parent;
    private ArrayList<ZoneGeographique> enfants = new ArrayList<>();
    private ArrayList<Service> services = new ArrayList<>();
    private ArrayList<Signalement> signalements = new ArrayList<>();

    public ZoneGeographique() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public TypeZone getTypeZone() {
        return typeZone;
    }

    public void setTypeZone(TypeZone typeZone) {
        this.typeZone = typeZone;
    }

    public String getCodePostal() {
        return codePostal;
    }

    public void setCodePostal(String codePostal) {
        this.codePostal = codePostal;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ZoneGeographique getParent() {
        return parent;
    }

    public void setParent(ZoneGeographique parent) {
        this.parent = parent;
    }

    public ArrayList<ZoneGeographique> getEnfants() {
        return enfants;
    }

    public void setEnfants(ArrayList<ZoneGeographique> enfants) {
        this.enfants = enfants;
    }

    public ArrayList<Service> getServices() {
        return services;
    }

    public void setServices(ArrayList<Service> services) {
        this.services = services;
    }

    public ArrayList<Signalement> getSignalements() {
        return signalements;
    }

    public void setSignalements(ArrayList<Signalement> signalements) {
        this.signalements = signalements;
    }

    // Met à jour les informations descriptives de la zone.
    public void modifierInformations(String nom, String codePostal, String description) {
        this.nom = nom;
        this.codePostal = codePostal;
        this.description = description;
    }

    // Vérifie si la zone actuelle se trouve sous la zone indiquée.
    public boolean estSousZoneDe(ZoneGeographique zone) {
        ZoneGeographique courante = this.parent;
        while (courante != null) {
            if (courante == zone) {
                return true;
            }
            courante = courante.parent;
        }
        return false;
    }

    // Retourne la zone parente de cette zone.
    public ZoneGeographique obtenirZoneParente() {
        return parent;
    }
}
