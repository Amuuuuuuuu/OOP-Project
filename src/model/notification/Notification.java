package model.notification;

import model.enums.*;
import model.intervention.*;
import model.signalement.*;
import model.utilisateur.*;

import java.time.LocalDateTime;

/**
 * Représente Notification, un élément du modèle métier de CiviTrack.
 */
public class Notification {
    private long id;
    private String titre;
    private String contenu;
    private LocalDateTime dateCreation;
    private LocalDateTime dateEnvoi;
    private LocalDateTime dateLecture;
    private TypeNotification type;
    private CanalNotification canal;
    private StatutEnvoi statutEnvoi;
    private Utilisateur destinataire;
    private Signalement signalement;
    private Intervention intervention;

    public Notification() {
        this.dateCreation = LocalDateTime.now();
        this.statutEnvoi = StatutEnvoi.EN_ATTENTE;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public LocalDateTime getDateEnvoi() {
        return dateEnvoi;
    }

    public void setDateEnvoi(LocalDateTime dateEnvoi) {
        this.dateEnvoi = dateEnvoi;
    }

    public LocalDateTime getDateLecture() {
        return dateLecture;
    }

    public void setDateLecture(LocalDateTime dateLecture) {
        this.dateLecture = dateLecture;
    }

    public TypeNotification getType() {
        return type;
    }

    public void setType(TypeNotification type) {
        this.type = type;
    }

    public CanalNotification getCanal() {
        return canal;
    }

    public void setCanal(CanalNotification canal) {
        this.canal = canal;
    }

    public StatutEnvoi getStatutEnvoi() {
        return statutEnvoi;
    }

    public void setStatutEnvoi(StatutEnvoi statutEnvoi) {
        this.statutEnvoi = statutEnvoi;
    }

    public Utilisateur getDestinataire() {
        return destinataire;
    }

    public void setDestinataire(Utilisateur destinataire) {
        this.destinataire = destinataire;
    }

    public Signalement getSignalement() {
        return signalement;
    }

    public void setSignalement(Signalement signalement) {
        this.signalement = signalement;
    }

    public Intervention getIntervention() {
        return intervention;
    }

    public void setIntervention(Intervention intervention) {
        this.intervention = intervention;
    }

    // Enregistre la date de lecture de la notification.
    public void marquerCommeLue() {
        this.dateLecture = LocalDateTime.now();
    }

    // Indique si la notification a été lue.
    public boolean estLue() {
        return dateLecture != null;
    }

    // Vérifie si la notification a été envoyée.
    public boolean estEnvoyee() {
        return statutEnvoi == StatutEnvoi.ENVOYEE;
    }
}
