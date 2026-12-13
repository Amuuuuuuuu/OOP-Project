package service;

import model.enums.TypeFichier;
import service.stockage.FichierEntrant;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.util.Locale;

/**
 * Vérifie le contenu réel des uploads sans faire confiance au type déclaré
 * par le client. Formats acceptés : JPEG, PNG, GIF, WebP et PDF.
 *
 * Le flux est remis en lecture intégrale après inspection de son en-tête ;
 * le stockage privé reste responsable de sa fermeture et de la limite de taille.
 */
public final class ValidateurFichierPieceJointe {
    private static final int TAILLE_ENTETE = 12;

    private ValidateurFichierPieceJointe() {
    }

    public static FichierEntrant valider(FichierEntrant fichier) throws IOException {
        if (fichier == null) {
            throw new IllegalArgumentException("Le fichier entrant est obligatoire.");
        }

        PushbackInputStream flux = new PushbackInputStream(fichier.contenu(), TAILLE_ENTETE);
        try {
            byte[] entete = flux.readNBytes(TAILLE_ENTETE);
            flux.unread(entete);

            TypeFichier typeDetecte = detecterType(entete);
            if (typeDetecte == null) {
                throw new IllegalArgumentException("Format de fichier non pris en charge ou contenu invalide.");
            }
            if (typeDetecte != fichier.type()) {
                throw new IllegalArgumentException("Le contenu réel du fichier ne correspond pas au type déclaré.");
            }
            verifierExtension(fichier.nomOriginal(), typeDetecte);
            return new FichierEntrant(fichier.nomOriginal(), typeDetecte, flux);
        } catch (IOException | RuntimeException erreur) {
            try {
                flux.close();
            } catch (IOException fermeture) {
                erreur.addSuppressed(fermeture);
            }
            throw erreur;
        }
    }

    private static TypeFichier detecterType(byte[] b) {
        if (b.length >= 3
                && u(b[0]) == 0xFF && u(b[1]) == 0xD8 && u(b[2]) == 0xFF) {
            return TypeFichier.IMAGE;
        }
        if (b.length >= 8
                && u(b[0]) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return TypeFichier.IMAGE;
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F'
                && b[3] == '8' && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return TypeFichier.IMAGE;
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return TypeFichier.IMAGE;
        }
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D'
                && b[3] == 'F' && b[4] == '-') {
            return TypeFichier.DOCUMENT;
        }
        return null;
    }

    private static void verifierExtension(String nom, TypeFichier type) {
        int point = nom.lastIndexOf('.');
        if (point <= 0 || point == nom.length() - 1) {
            throw new IllegalArgumentException("Le fichier doit avoir une extension prise en charge.");
        }
        String extension = nom.substring(point + 1).toLowerCase(Locale.ROOT);
        boolean valide = type == TypeFichier.IMAGE
                ? extension.equals("jpg") || extension.equals("jpeg")
                    || extension.equals("png") || extension.equals("gif")
                    || extension.equals("webp")
                : extension.equals("pdf");
        if (!valide) {
            throw new IllegalArgumentException("L'extension ne correspond pas aux formats pris en charge.");
        }
    }

    private static int u(byte valeur) {
        return valeur & 0xFF;
    }
}
