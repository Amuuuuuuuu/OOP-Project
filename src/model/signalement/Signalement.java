package model.signalement;

import model.enums.Priorite;
import model.enums.StatutSignalement;
import model.enums.TypeProbleme;
import model.geographie.ZoneGeographique;
import model.intervention.Affectation;
import model.notification.Notification;
import model.utilisateur.Citoyen;
import model.interfaces.Validable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Entité métier représentant un signalement CiviTrack.
 *
 * Le code de suivi anonyme est conservé uniquement en mémoire côté application.
 * La persistance doit exclusivement enregistrer son empreinte cryptographique.
 */
public class Signalement implements Validable {
    private long id;
    private UUID idOperation;
    private String reference;
    private transient String codeSuivi;
    private String titre;
    private String description;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;
    private LocalDateTime dateDecision;
    private TypeProbleme typeProbleme;
    private Priorite prioriteSuggeree;
    private Priorite priorite;
    private StatutSignalement statut;
    private BigDecimal latitude = BigDecimal.ZERO.setScale(7);
    private BigDecimal longitude = BigDecimal.ZERO.setScale(7);
    private String adresse;
    private boolean creeAnonymement;
    private Citoyen citoyenLie;
    private ZoneGeographique zone;
    private Signalement signalementOriginal;
    private ArrayList<ReponseQuestionnaire> reponsesQuestionnaire = new ArrayList<>();
    private ArrayList<HistoriqueStatut> historiques = new ArrayList<>();
    private ArrayList<Commentaire> commentaires = new ArrayList<>();
    private ArrayList<Confirmation> confirmations = new ArrayList<>();
    private ArrayList<Contestation> contestations = new ArrayList<>();
    private ArrayList<PieceJointe> piecesJointes = new ArrayList<>();
    private ArrayList<Affectation> affectations = new ArrayList<>();
    private ArrayList<Notification> notifications = new ArrayList<>();

    public Signalement() {
        this.dateCreation = LocalDateTime.now();
        this.dateModification = this.dateCreation;
        this.statut = StatutSignalement.EN_ATTENTE_VALIDATION;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public UUID getIdOperation() { return idOperation; }
    public void setIdOperation(UUID idOperation) { this.idOperation = idOperation; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    /** Code secret en clair, temporaire et non destiné à la persistance. */
    public String getCodeSuivi() { return codeSuivi; }
    public void setCodeSuivi(String codeSuivi) {
        if (!creeAnonymement && codeSuivi != null) {
            throw new IllegalStateException("Un code de suivi est réservé aux signalements anonymes.");
        }
        this.codeSuivi = codeSuivi;
    }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }
    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }
    public TypeProbleme getTypeProbleme() { return typeProbleme; }
    public void setTypeProbleme(TypeProbleme typeProbleme) { this.typeProbleme = typeProbleme; }
    public Priorite getPrioriteSuggeree() { return prioriteSuggeree; }
    public void setPrioriteSuggeree(Priorite prioriteSuggeree) { this.prioriteSuggeree = prioriteSuggeree; }
    public Priorite getPriorite() { return priorite; }
    public void setPriorite(Priorite priorite) { this.priorite = priorite; }
    public StatutSignalement getStatut() { return statut; }

    /**
     * Réservé à l'hydratation par la couche de persistance.
     * Les changements métier doivent passer par changerStatut et être tracés
     * avec HistoriqueStatut dans la même transaction par la couche Service/DAO.
     */
    public void setStatut(StatutSignalement statut) {
        if (statut == null) throw new IllegalArgumentException("Le statut est obligatoire.");
        this.statut = statut;
    }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) {
        if (latitude == null) throw new IllegalArgumentException("Latitude obligatoire.");
        BigDecimal value = latitude.setScale(7, RoundingMode.HALF_UP);
        if (value.compareTo(BigDecimal.valueOf(-90)) < 0 || value.compareTo(BigDecimal.valueOf(90)) > 0)
            throw new IllegalArgumentException("Latitude invalide.");
        this.latitude = value;
    }
    public void setLatitude(double latitude) { setLatitude(BigDecimal.valueOf(latitude)); }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) {
        if (longitude == null) throw new IllegalArgumentException("Longitude obligatoire.");
        BigDecimal value = longitude.setScale(7, RoundingMode.HALF_UP);
        if (value.compareTo(BigDecimal.valueOf(-180)) < 0 || value.compareTo(BigDecimal.valueOf(180)) > 0)
            throw new IllegalArgumentException("Longitude invalide.");
        this.longitude = value;
    }
    public void setLongitude(double longitude) { setLongitude(BigDecimal.valueOf(longitude)); }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public boolean isCreeAnonymement() { return creeAnonymement; }
    public void setCreeAnonymement(boolean creeAnonymement) {
        if (!creeAnonymement && codeSuivi != null)
            throw new IllegalStateException("Supprimez le code de suivi avant de lier le signalement à un compte.");
        this.creeAnonymement = creeAnonymement;
    }
    public Citoyen getCitoyenLie() { return citoyenLie; }
    public void setCitoyenLie(Citoyen citoyenLie) { this.citoyenLie = citoyenLie; }
    public ZoneGeographique getZone() { return zone; }
    public void setZone(ZoneGeographique zone) { this.zone = zone; }
    public Signalement getSignalementOriginal() { return signalementOriginal; }

    /**
     * Réservé à l'hydratation par la couche de persistance.
     * Pour une opération métier, utiliser marquerCommeDoublon().
     */
    public void setSignalementOriginal(Signalement original) {
        if (original == this) throw new IllegalArgumentException("Un signalement ne peut pas être son propre doublon.");
        if (original != null && original.getSignalementOriginal() != null)
            throw new IllegalArgumentException("Un doublon ne peut pas être l'original d'un autre doublon.");
        this.signalementOriginal = original;
    }

    /**
     * Associe l'original et change le statut en une seule opération métier.
     */
    public void marquerCommeDoublon(Signalement original) {
        if (original == null)
            throw new IllegalArgumentException("Le signalement original est obligatoire.");
        if (original == this)
            throw new IllegalArgumentException("Un signalement ne peut pas être son propre doublon.");
        if (original.getSignalementOriginal() != null)
            throw new IllegalArgumentException("Un doublon ne peut pas être l'original d'un autre doublon.");
        if (!transitionAutorisee(statut, StatutSignalement.DOUBLON))
            throw new IllegalStateException("Ce signalement ne peut pas devenir un doublon depuis son statut actuel.");
        this.signalementOriginal = original;
        changerStatut(StatutSignalement.DOUBLON);
    }

    public ArrayList<ReponseQuestionnaire> getReponsesQuestionnaire() { return new ArrayList<>(reponsesQuestionnaire); }
    public void setReponsesQuestionnaire(ArrayList<ReponseQuestionnaire> value) { this.reponsesQuestionnaire = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<HistoriqueStatut> getHistoriques() { return new ArrayList<>(historiques); }
    public void setHistoriques(ArrayList<HistoriqueStatut> value) { this.historiques = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<Commentaire> getCommentaires() { return new ArrayList<>(commentaires); }
    public void setCommentaires(ArrayList<Commentaire> value) { this.commentaires = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<Confirmation> getConfirmations() { return new ArrayList<>(confirmations); }
    public void setConfirmations(ArrayList<Confirmation> value) { this.confirmations = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<Contestation> getContestations() { return new ArrayList<>(contestations); }
    public void setContestations(ArrayList<Contestation> value) { this.contestations = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<PieceJointe> getPiecesJointes() { return new ArrayList<>(piecesJointes); }
    public void setPiecesJointes(ArrayList<PieceJointe> value) { this.piecesJointes = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<Affectation> getAffectations() { return new ArrayList<>(affectations); }
    public void setAffectations(ArrayList<Affectation> value) { this.affectations = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public ArrayList<Notification> getNotifications() { return new ArrayList<>(notifications); }
    public void setNotifications(ArrayList<Notification> value) { this.notifications = value == null ? new ArrayList<>() : new ArrayList<>(value); }

    public void modifierDescription(String description) {
        if (description == null || description.trim().isEmpty())
            throw new IllegalArgumentException("La description est obligatoire.");
        this.description = description.trim();
        toucher();
    }

    /**
     * Valide uniquement la transition métier. La couche Service doit vérifier
     * le rôle de l'acteur et enregistrer l'historique atomiquement avec la mise à jour.
     */
    public void changerStatut(StatutSignalement nouveauStatut) {
        if (nouveauStatut == null) throw new IllegalArgumentException("Le nouveau statut est obligatoire.");
        if (nouveauStatut == StatutSignalement.DOUBLON && signalementOriginal == null)
            throw new IllegalStateException("Un signalement doit référencer son original avant de devenir un doublon.");
        if (statut == nouveauStatut) return;
        if (!transitionAutorisee(statut, nouveauStatut))
            throw new IllegalStateException("Transition de statut interdite : " + statut + " -> " + nouveauStatut);
        this.statut = nouveauStatut;
        toucher();
    }

    private boolean transitionAutorisee(StatutSignalement actuel, StatutSignalement suivant) {
        if (actuel == null) return false;
        switch (actuel) {
            case EN_ATTENTE_VALIDATION:
                return suivant == StatutSignalement.VALIDE
                    || suivant == StatutSignalement.REJETE || suivant == StatutSignalement.DOUBLON;
            case VALIDE:
                return suivant == StatutSignalement.AFFECTE_AU_SERVICE_COMPETENT;
            case AFFECTE_AU_SERVICE_COMPETENT:
                return suivant == StatutSignalement.INTERVENTION_PROGRAMMEE
                    || suivant == StatutSignalement.EN_COURS_INTERVENTION
                    || suivant == StatutSignalement.RESOLU;
            case INTERVENTION_PROGRAMMEE:
                return suivant == StatutSignalement.EN_COURS_INTERVENTION
                    || suivant == StatutSignalement.AFFECTE_AU_SERVICE_COMPETENT
                    || suivant == StatutSignalement.RESOLU;
            case EN_COURS_INTERVENTION:
                return suivant == StatutSignalement.INTERVENTION_PROGRAMMEE
                    || suivant == StatutSignalement.AFFECTE_AU_SERVICE_COMPETENT
                    || suivant == StatutSignalement.RESOLU;
            case RESOLU:
                return suivant == StatutSignalement.VALIDE;
            case REJETE:
            case DOUBLON:
            default:
                return false;
        }
    }

    public void definirPrioriteSuggeree(Priorite prioriteSuggeree) {
        this.prioriteSuggeree = prioriteSuggeree;
        toucher();
    }

    public void definirPrioriteFinale(Priorite priorite) {
        this.priorite = priorite;
        toucher();
    }

    /** Compatibilité avec l'ancien nom utilisé dans certains exercices. */
    public void definirPriorite(Priorite priorite) { definirPrioriteFinale(priorite); }

    public Duration calculerDureeDepuisCreation() {
        return dateCreation == null ? Duration.ZERO : Duration.between(dateCreation, LocalDateTime.now());
    }

    @Override
    public boolean peutEtreValide() {
        return statut == StatutSignalement.EN_ATTENTE_VALIDATION;
    }

    @Override
    public void valider() {
        if (!peutEtreValide()) throw new IllegalStateException("Signalement non validable : " + statut);
        changerStatut(StatutSignalement.VALIDE);
        dateDecision = LocalDateTime.now();
    }

    @Override
    public void rejeter() {
        if (!peutEtreValide()) throw new IllegalStateException("Signalement non rejetable : " + statut);
        changerStatut(StatutSignalement.REJETE);
        dateDecision = LocalDateTime.now();
    }

    private void toucher() { dateModification = LocalDateTime.now(); }
}
