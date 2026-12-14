package service.authentification;

/** Contrat de hachage et de vérification des mots de passe. */
public interface HacheurMotDePasse {

    /** Produit une empreinte salée à partir du secret fourni. */
    String hacher(char[] motDePasse);

    /** Vérifie un secret contre une empreinte encodée. */
    boolean verifier(char[] motDePasse, String empreinte);
}
