package model.utilisateur;

import model.enums.CanalNotification;
import model.interfaces.Notifiable;
import model.notification.Notification;
import model.signalement.Commentaire;

import java.time.LocalDateTime;
import java.util.ArrayList;

/** Classe abstraite regroupant les informations communes aux utilisateurs. */
public abstract class Utilisateur implements Notifiable {
    private long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    /** Empreinte du mot de passe. Le mot de passe en clair ne doit jamais être stocké ici. */
    private String motDePasseHash;
    private LocalDateTime dateCreation;
    private boolean actif;
    private ArrayList<Commentaire> commentaires = new ArrayList<>();
    private ArrayList<Notification> notifications = new ArrayList<>();

    protected Utilisateur() {
        dateCreation = LocalDateTime.now();
        actif = true;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getMotDePasseHash() { return motDePasseHash; }

    /** Reçoit exclusivement une empreinte produite par le service d'authentification. */
    public void setMotDePasseHash(String motDePasseHash) {
        if (motDePasseHash == null || motDePasseHash.trim().isEmpty())
            throw new IllegalArgumentException("L'empreinte du mot de passe est obligatoire.");
        this.motDePasseHash = motDePasseHash;
    }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
    public ArrayList<Commentaire> getCommentaires() { return new ArrayList<>(commentaires); }
    public void setCommentaires(ArrayList<Commentaire> commentaires) { this.commentaires = commentaires == null ? new ArrayList<>() : new ArrayList<>(commentaires); }
    public ArrayList<Notification> getNotifications() { return new ArrayList<>(notifications); }
    public void setNotifications(ArrayList<Notification> notifications) { this.notifications = notifications == null ? new ArrayList<>() : new ArrayList<>(notifications); }

    public void modifierProfil(String nom, String prenom, String telephone) {
        if (nom == null || nom.trim().isEmpty() || prenom == null || prenom.trim().isEmpty())
            throw new IllegalArgumentException("Le nom et le prénom sont obligatoires.");
        this.nom = nom.trim();
        this.prenom = prenom.trim();
        this.telephone = telephone;
    }

    public void changerMotDePasseHache(String nouvelleEmpreinte) {
        setMotDePasseHash(nouvelleEmpreinte);
    }

    public void activerCompte() { actif = true; }
    public void desactiverCompte() { actif = false; }

    /** Les utilisateurs sans préférences spécifiques acceptent les canaux disponibles. */
    @Override
    public boolean accepteCanal(CanalNotification canal) {
        return canal != null;
    }
}
