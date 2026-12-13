package model.utilisateur;

import model.intervention.Intervention;
import model.intervention.Service;
import java.util.ArrayList;

/**
 * Représente Agent, un élément du modèle métier de CiviTrack.
 */
public class Agent extends Employe {
    private ArrayList<Intervention> interventions = new ArrayList<>();

    public Agent() {
    }

    /**
     * Un Agent doit toujours être rattaché à un Service, conformément
     * à la contrainte métier et à la contrainte SQL.
     */
    @Override
    public void setService(Service service) {
        if (service == null)
            throw new IllegalArgumentException("Un agent doit être rattaché à un service.");
        super.setService(service);
    }

    public ArrayList<Intervention> getInterventions() {
        return new ArrayList<>(interventions);
    }

    public void setInterventions(ArrayList<Intervention> interventions) {
        this.interventions = interventions == null ? new ArrayList<>() : new ArrayList<>(interventions);
    }
}
