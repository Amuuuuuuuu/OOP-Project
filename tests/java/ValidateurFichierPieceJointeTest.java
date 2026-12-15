import model.enums.TypeFichier;
import service.ValidateurFichierPieceJointe;
import service.stockage.FichierEntrant;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public final class ValidateurFichierPieceJointeTest {
    public static void main(String[] args) throws Exception {
        byte[] png = new byte[] {
                (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0, 42, 43
        };
        FichierEntrant valide = ValidateurFichierPieceJointe.valider(
                new FichierEntrant("photo.PNG", TypeFichier.IMAGE, new ByteArrayInputStream(png)));
        assert java.util.Arrays.equals(png, valide.contenu().readAllBytes());
        valide.contenu().close();

        byte[] pdf = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        FichierEntrant document = ValidateurFichierPieceJointe.valider(
                new FichierEntrant("preuve.pdf", TypeFichier.DOCUMENT, new ByteArrayInputStream(pdf)));
        assert java.util.Arrays.equals(pdf, document.contenu().readAllBytes());
        document.contenu().close();

        rejeter(new FichierEntrant("fake.pdf", TypeFichier.DOCUMENT, new ByteArrayInputStream(png)));
        rejeter(new FichierEntrant("photo.png", TypeFichier.DOCUMENT, new ByteArrayInputStream(png)));
        rejeter(new FichierEntrant("unknown.bin", TypeFichier.IMAGE, new ByteArrayInputStream(new byte[] {1, 2, 3, 4})));
        rejeter(new FichierEntrant("photo.exe", TypeFichier.IMAGE, new ByteArrayInputStream(png)));
        System.out.println("ValidateurFichierPieceJointeTest: OK");
    }

    private static void rejeter(FichierEntrant fichier) throws Exception {
        boolean rejete = false;
        try {
            ValidateurFichierPieceJointe.valider(fichier);
        } catch (IllegalArgumentException expected) {
            rejete = true;
        }
        assert rejete;
    }
}
