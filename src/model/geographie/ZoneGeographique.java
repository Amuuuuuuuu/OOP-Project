package model.geographie;

import model.enums.TypeZone;
import model.intervention.Service;
import model.signalement.Signalement;

import java.util.ArrayList;

/** Représente une zone géographique et sa hiérarchie. */
public class ZoneGeographique {
    private long id;
    private String nom;
    private TypeZone typeZone;
    private String codePostal;
    private String description;
    /** Limites spatiales au format WKT, converties en GEOMETRY SRID 4326 par le DAO. */
    private String limitesGeographiques;
    private ZoneGeographique parent;
    private ArrayList<ZoneGeographique> enfants = new ArrayList<>();
    private ArrayList<Service> services = new ArrayList<>();
    private ArrayList<Signalement> signalements = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public TypeZone getTypeZone() { return typeZone; }
    public void setTypeZone(TypeZone typeZone) { this.typeZone = typeZone; }
    public String getCodePostal() { return codePostal; }
    public void setCodePostal(String codePostal) { this.codePostal = codePostal; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLimitesGeographiques() { return limitesGeographiques; }
    public void setLimitesGeographiques(String limitesGeographiques) { this.limitesGeographiques = limitesGeographiques; }
    public ZoneGeographique getParent() { return parent; }

    /**
     * Met à jour les deux côtés de la relation parent/enfants et refuse
     * l'auto-parenté ainsi que tout cycle, y compris indirect.
     */
    public void setParent(ZoneGeographique nouveauParent) {
        if (nouveauParent == this)
            throw new IllegalArgumentException("Une zone ne peut pas être son propre parent.");

        for (ZoneGeographique courant = nouveauParent; courant != null; courant = courant.parent) {
            if (courant == this)
                throw new IllegalArgumentException("La hiérarchie géographique ne peut pas contenir de cycle.");
        }

        if (parent == nouveauParent) return;
        if (parent != null) parent.enfants.remove(this);
        parent = nouveauParent;
        if (nouveauParent != null && !nouveauParent.enfants.contains(this))
            nouveauParent.enfants.add(this);
    }

    public ArrayList<ZoneGeographique> getEnfants() { return new ArrayList<>(enfants); }

    /**
     * Remplace les enfants après validation complète, afin qu'une entrée
     * invalide ne laisse pas la hiérarchie partiellement modifiée.
     */
    public void setEnfants(ArrayList<ZoneGeographique> nouveauxEnfants) {
        if (nouveauxEnfants != null) {
            for (ZoneGeographique enfant : nouveauxEnfants) {
                if (enfant == null)
                    throw new IllegalArgumentException("Un enfant ne peut pas être null.");

                for (ZoneGeographique courant = this; courant != null; courant = courant.parent) {
                    if (courant == enfant)
                        throw new IllegalArgumentException("La hiérarchie géographique ne peut pas contenir de cycle.");
                }
            }
        }

        for (ZoneGeographique enfant : new ArrayList<>(enfants)) {
            enfant.setParent(null);
        }

        if (nouveauxEnfants == null) return;

        for (ZoneGeographique enfant : nouveauxEnfants) {
            enfant.setParent(this);
        }
    }

    public ArrayList<Service> getServices() { return new ArrayList<>(services); }
    public void setServices(ArrayList<Service> services) { this.services = services == null ? new ArrayList<>() : new ArrayList<>(services); }
    public ArrayList<Signalement> getSignalements() { return new ArrayList<>(signalements); }
    public void setSignalements(ArrayList<Signalement> signalements) { this.signalements = signalements == null ? new ArrayList<>() : new ArrayList<>(signalements); }

    public void modifierInformations(String nom, String codePostal, String description) {
        if (nom == null || nom.trim().isEmpty())
            throw new IllegalArgumentException("Le nom de la zone est obligatoire.");
        this.nom = nom.trim();
        this.codePostal = codePostal;
        this.description = description;
    }

    public boolean estSousZoneDe(ZoneGeographique zone) {
        if (zone == null) return false;
        ZoneGeographique courante = parent;
        while (courante != null) {
            if (courante == zone) return true;
            courante = courante.parent;
        }
        return false;
    }

    public ZoneGeographique obtenirZoneParente() { return parent; }
}
