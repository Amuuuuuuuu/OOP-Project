package service;

import model.utilisateur.Utilisateur;

import java.util.Optional;

/**
 * Fournit l'identité authentifiée à partir du contexte de session côté serveur.
 *
 * L'implémentation de production doit être alimentée par le mécanisme
 * d'authentification du Backend. Elle ne doit jamais lire une identité
 * déclarée dans une requête JavaFX ou dans les données envoyées par le client.
 */
@FunctionalInterface
public interface ContexteAuthentification {

    /**
     * Retourne l'utilisateur associé à la session authentifiée courante.
     *
     * @return utilisateur connecté, ou Optional.empty() si aucune session
     *         authentifiée n'est active.
     */
    Optional<Utilisateur> getUtilisateurConnecte();
}
