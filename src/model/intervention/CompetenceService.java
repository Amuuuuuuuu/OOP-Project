package model.intervention;

import model.enums.*;
/**
 * Représente CompetenceService, un élément du modèle métier de CiviTrack.
 */
public class CompetenceService {
    private long id;
    private TypeProbleme typeProbleme;
    private String description;
    private Service service;

    public CompetenceService() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public TypeProbleme getTypeProbleme() {
        return typeProbleme;
    }

    public void setTypeProbleme(TypeProbleme typeProbleme) {
        this.typeProbleme = typeProbleme;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }

    // Modifie la description de l’objet.
    public void modifierDescription(String description) {
        this.description = description;
    }

    // Vérifie si le type de problème correspond à la compétence.
    public boolean estCompatible(TypeProbleme type) {
        return this.typeProbleme == type;
    }
}
