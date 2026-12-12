package model.signalement;

import model.enums.*;
import model.geographie.*;
import model.interfaces.*;
import model.intervention.*;
import model.notification.*;
import model.utilisateur.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Représente Signalement, un élément du modèle métier de CiviTrack.
 */
public class Signalement implements Validable {
    private int id;
    private String idOperation;
    private String reference;
    private String codeSuivi;
    private String titre;
    private String description;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;
    private LocalDateTime dateDecision;
    private TypeProbleme typeProbleme;
    private Priorite prioriteSuggeree;
    private Priorite priorite;
    private StatutSignalement statut;
    private double latitude;
    private double longitude;
    private String adresse;
    private boolean creeAnonymement;
    private Citoyen createur;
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

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIdOperation() {
        return idOperation;
    }

    public void setIdOperation(String idOperation) {
        this.idOperation = idOperation;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getCodeSuivi() {
        return codeSuivi;
    }

    public void setCodeSuivi(String codeSuivi) {
        this.codeSuivi = codeSuivi;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDateTime getDateModification() {
        return dateModification;
    }

    public void setDateModification(LocalDateTime dateModification) {
        this.dateModification = dateModification;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(LocalDateTime dateDecision) {
        this.dateDecision = dateDecision;
    }

    public TypeProbleme getTypeProbleme() {
        return typeProbleme;
    }

    public void setTypeProbleme(TypeProbleme typeProbleme) {
        this.typeProbleme = typeProbleme;
    }

    public Priorite getPrioriteSuggeree() {
        return prioriteSuggeree;
    }

    public void setPrioriteSuggeree(Priorite prioriteSuggeree) {
        this.prioriteSuggeree = prioriteSuggeree;
    }

    public Priorite getPriorite() {
        return priorite;
    }

    public void setPriorite(Priorite priorite) {
        this.priorite = priorite;
    }

    public StatutSignalement getStatut() {
        return statut;
    }

    public void setStatut(StatutSignalement statut) {
        this.statut = statut;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public boolean isCreeAnonymement() {
        return creeAnonymement;
    }

    public void setCreeAnonymement(boolean creeAnonymement) {
        this.creeAnonymement = creeAnonymement;
    }

    public Citoyen getCreateur() {
        return createur;
    }

    public void setCreateur(Citoyen createur) {
        this.createur = createur;
    }

    public ZoneGeographique getZone() {
        return zone;
    }

    public void setZone(ZoneGeographique zone) {
        this.zone = zone;
    }

    public Signalement getSignalementOriginal() {
        return signalementOriginal;
    }

    public void setSignalementOriginal(Signalement signalementOriginal) {
        if (signalementOriginal == this) {
            throw new IllegalArgumentException("Un signalement ne peut pas être son propre doublon.");
        }
        if (signalementOriginal != null && signalementOriginal.getSignalementOriginal() != null) {
            throw new IllegalArgumentException("Un signalement doublon ne peut pas être l'original d'un autre doublon.");
        }
        this.signalementOriginal = signalementOriginal;
    }

    public ArrayList<ReponseQuestionnaire> getReponsesQuestionnaire() {
        return reponsesQuestionnaire;
    }

    public void setReponsesQuestionnaire(ArrayList<ReponseQuestionnaire> reponsesQuestionnaire) {
        this.reponsesQuestionnaire = reponsesQuestionnaire;
    }

    public ArrayList<HistoriqueStatut> getHistoriques() {
        return historiques;
    }

    public void setHistoriques(ArrayList<HistoriqueStatut> historiques) {
        this.historiques = historiques;
    }

    public ArrayList<Commentaire> getCommentaires() {
        return commentaires;
    }

    public void setCommentaires(ArrayList<Commentaire> commentaires) {
        this.commentaires = commentaires;
    }

    public ArrayList<Confirmation> getConfirmations() {
        return confirmations;
    }

    public void setConfirmations(ArrayList<Confirmation> confirmations) {
        this.confirmations = confirmations;
    }

    public ArrayList<Contestation> getContestations() {
        return contestations;
    }

    public void setContestations(ArrayList<Contestation> contestations) {
        this.contestations = contestations;
    }

    public ArrayList<PieceJointe> getPiecesJointes() {
        return piecesJointes;
    }

    public void setPiecesJointes(ArrayList<PieceJointe> piecesJointes) {
        this.piecesJointes = piecesJointes;
    }

    public ArrayList<Affectation> getAffectations() {
        return affectations;
    }

    public void setAffectations(ArrayList<Affectation> affectations) {
        this.affectations = affectations;
    }

    public ArrayList<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(ArrayList<Notification> notifications) {
        this.notifications = notifications;
    }

    // Modifie la description de l’objet.
    public void modifierDescription(String description) {
        this.description = description;
        this.dateModification = LocalDateTime.now();
    }

    // Change le statut du signalement.
    public void changerStatut(StatutSignalement statut) {
        this.statut = statut;
        this.dateModification = LocalDateTime.now();
    }

    // Enregistre la priorité suggérée à partir des réponses au questionnaire.
    public void definirPrioriteSuggeree(Priorite prioriteSuggeree) {
        this.prioriteSuggeree = prioriteSuggeree;
        this.dateModification = LocalDateTime.now();
    }

    // Enregistre la priorité finale décidée par l'administrateur.
    public void definirPrioriteFinale(Priorite priorite) {
        this.priorite = priorite;
        this.dateModification = LocalDateTime.now();
    }

    // Compatibilité avec l'ancien nom de méthode utilisé dans le modèle.
    public void definirPriorite(Priorite priorite) {
        definirPrioriteFinale(priorite);
    }

    // Calcule le temps écoulé depuis la création.
    public Duration calculerDureeDepuisCreation() {
        return Duration.between(dateCreation, LocalDateTime.now());
    }

    @Override
    // Indique si l’objet peut être validé.
    public boolean peutEtreValide() {
        return statut == StatutSignalement.EN_ATTENTE_VALIDATION;
    }

    @Override
    // Effectue la validation de l’objet.
    public void valider() {
        if (!peutEtreValide()) {
            throw new IllegalStateException("Signalement non validable : " + statut);
        }
        changerStatut(StatutSignalement.VALIDE);
        this.dateDecision = LocalDateTime.now();
    }

    @Override
    // Refuse la validation de l’objet.
    public void rejeter() {
        if (!peutEtreValide()) {
            throw new IllegalStateException("Signalement non rejetable : " + statut);
        }
        changerStatut(StatutSignalement.REJETE);
        this.dateDecision = LocalDateTime.now();
    }
}
