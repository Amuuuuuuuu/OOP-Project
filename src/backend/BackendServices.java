package backend;

import dao.jdbc.JdbcNotificationDAO;
import dao.jdbc.JdbcUtilisateurDAO;
import service.NotificationService;
import service.PieceJointeService;
import service.SignalementService;
import service.authentification.BackendAuthentification;
import service.stockage.ConfigurationStockagePrive;

import java.io.IOException;
import java.util.Objects;

/** Composition des Services métier exposés par les routes HTTP. */
public final class BackendServices {
    private final SignalementService signalements;
    private final NotificationService notifications;
    private final PieceJointeService piecesJointes;

    public BackendServices(BackendAuthentification authentification) throws IOException {
        Objects.requireNonNull(authentification, "BackendAuthentification obligatoire.");
        var contexte = authentification.contexteAuthentification();
        this.signalements = new SignalementService(contexte);
        this.notifications = new NotificationService(
                new JdbcNotificationDAO(), new JdbcUtilisateurDAO(), contexte);
        this.piecesJointes = new PieceJointeService(
                ConfigurationStockagePrive.creerDepuisEnvironnement(), contexte);
    }

    public SignalementService signalements() { return signalements; }
    public NotificationService notifications() { return notifications; }
    public PieceJointeService piecesJointes() { return piecesJointes; }
}
