package model.utilisateur;

import model.enums.*;
import model.interfaces.*;
import model.notification.*;
import model.signalement.*;

import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Classe abstraite qui regroupe les informations communes aux utilisateurs.
 */
public abstract class Utilisateur implements Notifiable {
    private int id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String motDePasse;
    private LocalDateTime dateCreation;
    private boolean actif;
    private ArrayList<Commentaire> commentaires = new ArrayList<>();
    private ArrayList<Notification> notifications = new ArrayList<>();

    protected Utilisateur() {
        this.dateCreation = LocalDateTime.now();
        this.actif = true;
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

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public ArrayList<Commentaire> getCommentaires() {
        return commentaires;
    }

    public void setCommentaires(ArrayList<Commentaire> commentaires) {
        this.commentaires = commentaires;
    }

    public ArrayList<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(ArrayList<Notification> notifications) {
        this.notifications = notifications;
    }

    // Met à jour les principales informations du profil.
    public void modifierProfil(String nom, String prenom, String telephone) {
        this.nom = nom;
        this.prenom = prenom;
        this.telephone = telephone;
    }

    // Remplace le mot de passe enregistré.
    public void changerMotDePasse(String nouveauMotDePasseHache) {
        this.motDePasse = nouveauMotDePasseHache;
    }

    // Active le compte utilisateur.
    public void activerCompte() {
        this.actif = true;
    }

    // Désactive le compte utilisateur.
    public void desactiverCompte() {
        this.actif = false;
    }

    @Override
    // Exécute cette opération métier de la classe.
    public boolean accepteCanal(CanalNotification canal) {
        return true;
    }
}
