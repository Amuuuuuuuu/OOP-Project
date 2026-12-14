package model;

import model.notification.Notification;
import model.utilisateur.Citoyen;

/**
 * Point d’entrée du programme CiviTrack.
 * Cette classe contient un petit exemple pour vérifier le modèle.
 */
public class Main {

    public static void main(String[] args) {
        // Création d’un citoyen et renseignement de ses informations principales.
        Citoyen citoyen = new Citoyen();
        citoyen.setNom("Ali");
        citoyen.setPrenom("Ben Salah");

        // Création d’une notification destinée au citoyen.
        Notification notification = new Notification();
        notification.setTitre("Bienvenue");
        notification.setContenu("Votre compte CiviTrack est prêt.");
        notification.setDestinataire(citoyen);

        // Affichage d’informations pour vérifier le fonctionnement du modèle.
        System.out.println("CiviTrack - Projet Java");
        System.out.println("Citoyen : " + citoyen.getPrenom() + " " + citoyen.getNom());
        System.out.println("Notification : " + notification.getTitre());
    }
}
