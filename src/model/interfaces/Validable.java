package model.interfaces;

/**
 * Définit les opérations que les classes concernées doivent fournir.
 */
public interface Validable {
    boolean peutEtreValide();

    void valider();

    void rejeter();
}
