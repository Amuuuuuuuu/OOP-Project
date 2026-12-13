package model.utilisateur;

import model.intervention.Affectation;
import java.util.ArrayList;

/**
 * Représente Administrateur, un élément du modèle métier de CiviTrack.
 */
public class Administrateur extends Employe {
    private ArrayList<Affectation> affectationsCreees = new ArrayList<>();

    public Administrateur() {
    }

    public ArrayList<Affectation> getAffectationsCreees() {
        return new ArrayList<>(affectationsCreees);
    }

    public void setAffectationsCreees(ArrayList<Affectation> affectationsCreees) {
        this.affectationsCreees = affectationsCreees == null ? new ArrayList<>() : new ArrayList<>(affectationsCreees);
    }
}
