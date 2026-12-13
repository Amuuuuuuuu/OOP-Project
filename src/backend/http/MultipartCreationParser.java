package backend.http;

import model.enums.TypeFichier;
import service.stockage.FichierEntrant;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parseur multipart borné pour le payload de création et ses fichiers. */
final class MultipartCreationParser {
    private static final int MAX_HEADERS_BYTES = 8 * 1024;
    private static final int MAX_METADATA_BYTES = 16 * 1024;
    private static final Pattern PARAMETRE = Pattern.compile(
            "(?:^|;)\\s*([a-zA-Z0-9_-]+)\\s*=\\s*(?:\"([^\"]*)\"|([^;\\s]*))");

    private MultipartCreationParser() { }

    static String extraireBoundary(String contentType) {
        if (contentType == null
                || !contentType.toLowerCase(Locale.ROOT).startsWith("multipart/form-data")) {
            throw new IllegalArgumentException("Content-Type multipart/form-data obligatoire.");
        }
        Matcher matcher = PARAMETRE.matcher(contentType);
        String boundary = null;
        while (matcher.find()) {
            if ("boundary".equalsIgnoreCase(matcher.group(1))) {
                boundary = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
                break;
            }
        }
        if (boundary == null || !boundary.matches("[A-Za-z0-9'()+_,./:=?-]{1,70}")) {
            throw new IllegalArgumentException("Boundary multipart invalide.");
        }
        return boundary;
    }

    static Resultat parser(byte[] corps, String boundary, long tailleMaxFichier, int nombreMaxFichiers) {
        if (corps == null || boundary == null || tailleMaxFichier <= 0 || nombreMaxFichiers <= 0) {
            throw new IllegalArgumentException("Paramètres multipart invalides.");
        }
        byte[] debut = ("--" + boundary + "\r\n").getBytes(StandardCharsets.US_ASCII);
        byte[] separateur = ("\r\n--" + boundary).getBytes(StandardCharsets.US_ASCII);
        if (!commencePar(corps, debut, 0)) {
            throw new IllegalArgumentException("Corps multipart mal formé.");
        }

        int curseur = debut.length;
        String metadata = null;
        List<FichierEntrant> fichiers = new ArrayList<>();
        try {
            while (true) {
                int finEntetes = indexOf(corps, new byte[]{'\r', '\n', '\r', '\n'}, curseur);
                if (finEntetes < 0 || finEntetes - curseur > MAX_HEADERS_BYTES) {
                    throw new IllegalArgumentException("En-têtes multipart invalides ou trop volumineux.");
                }
                Map<String, String> entetes = parserEntetes(
                        new String(corps, curseur, finEntetes - curseur, StandardCharsets.ISO_8859_1));
                int debutContenu = finEntetes + 4;
                int finContenu = indexOf(corps, separateur, debutContenu);
                if (finContenu < 0) throw new IllegalArgumentException("Délimiteur multipart final manquant.");

                String disposition = entetes.get("content-disposition");
                if (disposition == null || !disposition.toLowerCase(Locale.ROOT).startsWith("form-data")) {
                    throw new IllegalArgumentException("Disposition multipart invalide.");
                }
                Map<String, String> parametres = parserParametres(disposition);
                String nomChamp = parametres.get("name");
                String nomFichier = parametres.get("filename");
                int taille = finContenu - debutContenu;

                if ("metadata".equals(nomChamp) && nomFichier == null) {
                    if (metadata != null || taille > MAX_METADATA_BYTES) {
                        throw new IllegalArgumentException("Métadonnées absentes, dupliquées ou trop volumineuses.");
                    }
                    metadata = new String(corps, debutContenu, taille, StandardCharsets.UTF_8);
                } else if ("files".equals(nomChamp) && nomFichier != null) {
                    if (fichiers.size() >= nombreMaxFichiers || taille > tailleMaxFichier) {
                        throw new IllegalArgumentException("Nombre ou taille de fichiers dépassé.");
                    }
                    if (nomFichier.isBlank()) throw new IllegalArgumentException("Nom de fichier obligatoire.");
                    TypeFichier type = determinerType(nomFichier, entetes.get("content-type"));
                    byte[] contenu = Arrays.copyOfRange(corps, debutContenu, finContenu);
                    fichiers.add(new FichierEntrant(
                            nomFichier, type, new ByteArrayInputStream(contenu)));
                } else {
                    throw new IllegalArgumentException("Champ multipart inattendu.");
                }

                curseur = finContenu + separateur.length;
                if (commencePar(corps, new byte[]{'-', '-'}, curseur)) {
                    curseur += 2;
                    if (commencePar(corps, new byte[]{'\r', '\n'}, curseur)) curseur += 2;
                    if (curseur != corps.length) {
                        throw new IllegalArgumentException("Données inattendues après la fin multipart.");
                    }
                    break;
                }
                if (!commencePar(corps, new byte[]{'\r', '\n'}, curseur)) {
                    throw new IllegalArgumentException("Séparateur multipart invalide.");
                }
                curseur += 2;
            }

            if (metadata == null) throw new IllegalArgumentException("Partie metadata obligatoire.");
            return new Resultat(metadata, List.copyOf(fichiers));
        } catch (RuntimeException erreur) {
            fermer(fichiers);
            throw erreur;
        }
    }

    private static Map<String, String> parserEntetes(String texte) {
        Map<String, String> resultat = new HashMap<>();
        for (String ligne : texte.split("\\r\\n")) {
            int deuxPoints = ligne.indexOf(':');
            if (deuxPoints <= 0) throw new IllegalArgumentException("En-tête multipart invalide.");
            String nom = ligne.substring(0, deuxPoints).trim().toLowerCase(Locale.ROOT);
            String valeur = ligne.substring(deuxPoints + 1).trim();
            if (resultat.putIfAbsent(nom, valeur) != null) {
                throw new IllegalArgumentException("En-tête multipart dupliqué.");
            }
        }
        return resultat;
    }

    private static Map<String, String> parserParametres(String valeur) {
        Map<String, String> resultat = new HashMap<>();
        Matcher matcher = PARAMETRE.matcher(valeur);
        while (matcher.find()) {
            String nom = matcher.group(1).toLowerCase(Locale.ROOT);
            String contenu = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
            resultat.put(nom, contenu);
        }
        return resultat;
    }

    private static TypeFichier determinerType(String nom, String contentType) {
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT).split(";", 2)[0].trim();
        if ("application/pdf".equals(type)) return TypeFichier.DOCUMENT;
        if (type.startsWith("image/")) return TypeFichier.IMAGE;

        String nomMinuscule = nom.toLowerCase(Locale.ROOT);
        if (nomMinuscule.endsWith(".pdf")) return TypeFichier.DOCUMENT;
        if (nomMinuscule.endsWith(".jpg") || nomMinuscule.endsWith(".jpeg")
                || nomMinuscule.endsWith(".png") || nomMinuscule.endsWith(".gif")
                || nomMinuscule.endsWith(".webp")) return TypeFichier.IMAGE;
        throw new IllegalArgumentException("Type de fichier multipart non pris en charge.");
    }

    private static int indexOf(byte[] source, byte[] cible, int debut) {
        if (cible.length == 0) return debut;
        for (int i = Math.max(0, debut); i <= source.length - cible.length; i++) {
            int j = 0;
            while (j < cible.length && source[i + j] == cible[j]) j++;
            if (j == cible.length) return i;
        }
        return -1;
    }

    private static boolean commencePar(byte[] source, byte[] prefixe, int debut) {
        if (debut < 0 || debut + prefixe.length > source.length) return false;
        for (int i = 0; i < prefixe.length; i++) {
            if (source[debut + i] != prefixe[i]) return false;
        }
        return true;
    }

    private static void fermer(List<FichierEntrant> fichiers) {
        for (FichierEntrant fichier : fichiers) {
            try { fichier.contenu().close(); }
            catch (java.io.IOException ignored) { }
        }
    }

    record Resultat(String metadataJson, List<FichierEntrant> fichiers) { }
}
