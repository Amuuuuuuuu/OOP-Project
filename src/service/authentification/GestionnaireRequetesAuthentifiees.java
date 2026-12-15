package service.authentification;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Frontière applicative commune aux handlers Backend authentifiés.
 *
 * Le handler fournit uniquement le jeton de session et une opération métier.
 * L'identité est installée depuis le GestionnaireSessions pendant l'opération,
 * puis le contexte est systématiquement restauré, même en cas d'exception.
 */
public final class GestionnaireRequetesAuthentifiees {
    private final GestionnaireSessions gestionnaireSessions;

    public GestionnaireRequetesAuthentifiees(GestionnaireSessions gestionnaireSessions) {
        this.gestionnaireSessions = Objects.requireNonNull(
                gestionnaireSessions, "Le gestionnaire de sessions est obligatoire.");
    }

    /**
     * Exécute une opération sous l'identité issue du jeton présenté.
     *
     * @throws SecurityException si le jeton est absent, inconnu, expiré ou révoqué
     * @throws SQLException si le rechargement de l'utilisateur depuis la base échoue
     */
    public <T, E extends Exception> T executer(String jeton,
                                               OperationAuthentifiee<T, E> operation)
            throws SQLException, E {
        Objects.requireNonNull(operation, "L'opération authentifiée est obligatoire.");

        Optional<GestionnaireSessions.ContexteActif> contexte =
                gestionnaireSessions.activerSession(jeton);
        if (contexte.isEmpty()) {
            throw new SecurityException("Une session valide est obligatoire pour cette requête.");
        }

        try (GestionnaireSessions.ContexteActif scope = contexte.get()) {
            return operation.executer();
        }
    }

    @FunctionalInterface
    public interface OperationAuthentifiee<T, E extends Exception> {
        T executer() throws E;
    }
}
