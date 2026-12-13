package model.utilisateur;

import model.enums.CanalNotification;
import model.signalement.Confirmation;
import model.signalement.Contestation;
import model.signalement.Signalement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;

/**
 * Représente Citoyen, un élément du modèle métier de CiviTrack.
 */
public class Citoyen extends Utilisateur {
    private String adresse;
    private int points;
    private BigDecimal rayonNotification = BigDecimal.ZERO.setScale(2);
    private boolean notificationsInApp = true;
    private boolean notificationsEmail;
    private boolean notificationsSMS;
    private ArrayList<Signalement> signalements = new ArrayList<>();
    private ArrayList<Confirmation> confirmations = new ArrayList<>();
    private ArrayList<Contestation> contestations = new ArrayList<>();

    public Citoyen() {
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        if (points < 0) throw new IllegalArgumentException("Les points ne peuvent pas être négatifs.");
        this.points = points;
    }

    public BigDecimal getRayonNotification() {
        return rayonNotification;
    }

    public void setRayonNotification(BigDecimal rayonNotification) {
        if (rayonNotification == null || rayonNotification.signum() < 0)
            throw new IllegalArgumentException("Le rayon de notification doit être positif ou nul.");
        BigDecimal value = rayonNotification.setScale(2, RoundingMode.HALF_UP);
        if (value.precision() > 8)
            throw new IllegalArgumentException("Le rayon dépasse la précision DECIMAL(8,2).");
        this.rayonNotification = value;
    }

    public void setRayonNotification(double rayonNotification) {
        if (!Double.isFinite(rayonNotification))
            throw new IllegalArgumentException("Le rayon de notification doit être fini.");
        setRayonNotification(BigDecimal.valueOf(rayonNotification));
    }

    public boolean isNotificationsInApp() {
        return notificationsInApp;
    }

    public void setNotificationsInApp(boolean notificationsInApp) {
        this.notificationsInApp = notificationsInApp;
    }

    public boolean isNotificationsEmail() {
        return notificationsEmail;
    }

    public void setNotificationsEmail(boolean notificationsEmail) {
        this.notificationsEmail = notificationsEmail;
    }

    public boolean isNotificationsSMS() {
        return notificationsSMS;
    }

    public void setNotificationsSMS(boolean notificationsSMS) {
        this.notificationsSMS = notificationsSMS;
    }

    public ArrayList<Signalement> getSignalements() {
        return new ArrayList<>(signalements);
    }

    public void setSignalements(ArrayList<Signalement> signalements) {
        this.signalements = signalements == null ? new ArrayList<>() : new ArrayList<>(signalements);
    }

    public ArrayList<Confirmation> getConfirmations() {
        return new ArrayList<>(confirmations);
    }

    public void setConfirmations(ArrayList<Confirmation> confirmations) {
        this.confirmations = confirmations == null ? new ArrayList<>() : new ArrayList<>(confirmations);
    }

    public ArrayList<Contestation> getContestations() {
        return new ArrayList<>(contestations);
    }

    public void setContestations(ArrayList<Contestation> contestations) {
        this.contestations = contestations == null ? new ArrayList<>() : new ArrayList<>(contestations);
    }

    // Met à jour les canaux de notification choisis.
    public void modifierPreferences(boolean inApp, boolean email, boolean sms) {
        this.notificationsInApp = inApp;
        this.notificationsEmail = email;
        this.notificationsSMS = sms;
    }

    // Modifie le rayon de réception des notifications.
    public void modifierRayonNotification(double rayon) {
        setRayonNotification(rayon);
    }

    public void modifierRayonNotification(BigDecimal rayon) {
        setRayonNotification(rayon);
    }

    @Override
    public boolean accepteCanal(CanalNotification canal) {
        if (canal == null) return false;

        switch (canal) {
            case APPLICATION: return notificationsInApp;
            case EMAIL: return notificationsEmail;
            case SMS: return notificationsSMS;
            default: return false;
        }
    }
}
