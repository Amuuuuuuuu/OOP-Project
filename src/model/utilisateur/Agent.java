package model.utilisateur;

import model.intervention.Intervention;
import java.util.ArrayList;

/**
 * Représente Agent, un élément du modèle métier de CiviTrack.
 */
public class Agent extends Employe {
    private ArrayList<Intervention> interventions = new ArrayList<>();

    public Agent() {
    }

    public ArrayList<Intervention> getInterventions() {
        return interventions;
    }

    public void setInterventions(ArrayList<Intervention> interventions) {
        this.interventions = interventions;
    }
}
