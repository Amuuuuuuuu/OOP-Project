package backend.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import model.enums.CategoriePieceJointe;
import model.enums.TypeFichier;
import model.signalement.PieceJointe;
import service.FichierTelecharge;
import service.PieceJointeService;
import service.authentification.BackendAuthentification;
import service.stockage.FichierEntrant;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Routes HTTP privées pour les pièces jointes. Aucun chemin de stockage n'est exposé. */
final class RoutesPiecesJointesHttp {
    private static final int TAILLE_MAX_JSON = 4 * 1024;
    private static final long TAILLE_MAX_FICHIER = lireLimiteFichier();
    private static final Pattern LISTE = Pattern.compile("^/api/signalements/([1-9][0-9]*)/pieces-jointes$");
    private static final Pattern FICHIER = Pattern.compile("^/api/pieces-jointes/([1-9][0-9]*)(?:/(download))?$");

    private final BackendAuthentification authentification;
    private final PieceJointeService piecesJointes;
    private final ObjectMapper json = new ObjectMapper();

    RoutesPiecesJointesHttp(BackendAuthentification authentification, PieceJointeService piecesJointes) {
        if (authentification == null || piecesJointes == null) {
            throw new IllegalArgumentException("Authentification et service pièces jointes obligatoires.");
        }
        this.authentification = authentification;
        this.piecesJointes = piecesJointes;
    }

    void enregistrer(HttpServer serveur) {
        serveur.createContext("/api/pieces-jointes", this::fichier);
        serveur.createContext("/api/signalements/", this::signalement);
    }

    private void signalement(HttpExchange e) throws IOException {
        try (e) {
            Matcher m = LISTE.matcher(e.getRequestURI().getPath());
            if (!m.matches()) { erreur(e, 404, "Ressource introuvable."); return; }
            long signalementId = identifiant(m.group(1));
            if (signalementId <= 0) { erreur(e, 400, "Identifiant invalide."); return; }
            String method = e.getRequestMethod().toUpperCase(Locale.ROOT);
            String token = bearer(e);
            if (token == null) { erreur(e, 401, "Authentification Bearer obligatoire."); return; }

            if ("GET".equals(method)) {
                try {
                    List<PieceJointeDto> result = authentification.requetesAuthentifiees()
                            .executer(token, () -> {
                                try {
                                    return piecesJointes.consulterParSignalement(signalementId)
                                            .stream().map(RoutesPiecesJointesHttp::dto).toList();
                                } catch (SQLException | SecurityException ex) {
                                    throw new RouteOperationException(ex);
                                }
                            });
                    repondre(e, 200, result);
                } catch (SecurityException ex) { erreur(e, 401, "Session invalide."); }
                catch (RouteOperationException ex) {
                    if (ex.getCause() instanceof SecurityException) erreur(e, 403, "Consultation non autorisée.");
                    else erreur(e, 503, "Service temporairement indisponible.");
                }
                catch (IllegalArgumentException ex) { erreur(e, 404, "Signalement introuvable."); }
                catch (SQLException ex) { erreur(e, 503, "Service temporairement indisponible."); }
                return;
            }
            if (!"POST".equals(method)) {
                e.getResponseHeaders().set("Allow", "GET, POST");
                erreur(e, 405, "Méthode HTTP non autorisée.");
                return;
            }
            if (!"application/octet-stream".equals(mediaType(e))) {
                erreur(e, 415, "Content-Type application/octet-stream obligatoire.");
                return;
            }

            String fileName = e.getRequestHeaders().getFirst("X-File-Name");
            String typeValue = e.getRequestHeaders().getFirst("X-File-Type");
            String categoryValue = e.getRequestHeaders().getFirst("X-Attachment-Category");
            String description = e.getRequestHeaders().getFirst("X-Description");
            String interventionValue = e.getRequestHeaders().getFirst("X-Intervention-Id");
            TypeFichier type;
            CategoriePieceJointe category;
            Long interventionId = null;
            try {
                type = TypeFichier.valueOf(requiredHeader(typeValue, "X-File-Type"));
                category = CategoriePieceJointe.valueOf(requiredHeader(categoryValue, "X-Attachment-Category"));
                if (interventionValue != null && !interventionValue.isBlank()) {
                    interventionId = Long.parseLong(interventionValue);
                    if (interventionId <= 0) throw new NumberFormatException();
                }
                requiredHeader(fileName, "X-File-Name");
            } catch (IllegalArgumentException ex) {
                erreur(e, 400, "Métadonnées d'upload invalides.");
                return;
            }
            long declaredLength = -1;
            try {
                if (e.getRequestHeaders().getFirst("Content-Length") != null) {
                    declaredLength = parseLength(e.getRequestHeaders().getFirst("Content-Length"));
                }
            } catch (IOException invalide) {
                erreur(e, 400, "Content-Length invalide.");
                return;
            }
            if (declaredLength > TAILLE_MAX_FICHIER) {
                erreur(e, 413, "Fichier trop volumineux.");
                return;
            }

            try {
                Long finalInterventionId = interventionId;
                long id = authentification.requetesAuthentifiees().executer(token, () -> {
                    try (InputStream limited = new LimitingInputStream(e.getRequestBody(), TAILLE_MAX_FICHIER)) {
                        return piecesJointes.ajouter(signalementId, finalInterventionId, category,
                                description, new FichierEntrant(fileName, type, limited));
                    } catch (IOException | SQLException | SecurityException ex) {
                        throw new RouteOperationException(ex);
                    }
                });
                repondre(e, 201, new CreationPieceJointe(id));
            } catch (SecurityException ex) { erreur(e, 401, "Session invalide ou accès non autorisé."); }
            catch (RouteOperationException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof FichierTropGrandException) erreur(e, 413, "Fichier trop volumineux.");
                else if (cause instanceof IllegalArgumentException) erreur(e, 400, "Fichier ou métadonnées invalides.");
                else if (cause instanceof SecurityException) erreur(e, 403, "Ajout non autorisé pour ce dossier.");
                else erreur(e, 503, "Service temporairement indisponible.");
            } catch (IllegalArgumentException ex) { erreur(e, 400, "Fichier ou métadonnées invalides."); }
            catch (SQLException ex) { erreur(e, 503, "Service temporairement indisponible."); }
        }
    }

    private void fichier(HttpExchange e) throws IOException {
        try (e) {
            Matcher m = FICHIER.matcher(e.getRequestURI().getPath());
            if (!m.matches()) { erreur(e, 404, "Ressource introuvable."); return; }
            long id = identifiant(m.group(1));
            if (id <= 0) { erreur(e, 400, "Identifiant invalide."); return; }
            boolean download = m.group(2) != null;
            String method = e.getRequestMethod().toUpperCase(Locale.ROOT);
            String token = bearer(e);
            if (token == null) { erreur(e, 401, "Authentification Bearer obligatoire."); return; }

            if (download && "GET".equals(method)) {
                try {
                    FichierTelecharge file = authentification.requetesAuthentifiees()
                            .executer(token, () -> {
                                try { return piecesJointes.telecharger(id); }
                                catch (SQLException | IOException | SecurityException ex) { throw new RouteOperationException(ex); }
                            });
                    try (InputStream input = file.contenu()) {
                        e.getResponseHeaders().set("Content-Type", "application/octet-stream");
                        e.getResponseHeaders().set("Content-Disposition", disposition(file.nomOriginal()));
                        e.getResponseHeaders().set("Cache-Control", "no-store");
                        e.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
                        e.sendResponseHeaders(200, 0);
                        input.transferTo(e.getResponseBody());
                    }
                } catch (SecurityException ex) { erreur(e, 401, "Session invalide ou accès non autorisé."); }
                catch (RouteOperationException ex) {
                    if (ex.getCause() instanceof SecurityException) erreur(e, 403, "Téléchargement non autorisé.");
                    else if (ex.getCause() instanceof IllegalArgumentException) erreur(e, 404, "Pièce jointe introuvable.");
                    else erreur(e, 503, "Service temporairement indisponible.");
                } catch (IllegalArgumentException ex) { erreur(e, 404, "Pièce jointe introuvable."); }
                catch (SQLException ex) { erreur(e, 503, "Service temporairement indisponible."); }
                return;
            }
            if (download) { e.getResponseHeaders().set("Allow", "GET"); erreur(e, 405, "Méthode HTTP non autorisée."); return; }

            if ("PATCH".equals(method)) {
                if (!"application/json".equals(mediaType(e))) { erreur(e, 415, "Content-Type application/json obligatoire."); return; }
                byte[] body = e.getRequestBody().readNBytes(TAILLE_MAX_JSON + 1);
                if (body.length > TAILLE_MAX_JSON) { erreur(e, 413, "Corps HTTP trop volumineux."); return; }
                DescriptionDemande demande;
                try { demande = json.readValue(body, DescriptionDemande.class); }
                catch (JsonProcessingException ex) { erreur(e, 400, "Corps JSON invalide."); return; }
                finally { java.util.Arrays.fill(body, (byte) 0); }
                try {
                    authentification.requetesAuthentifiees().executer(token, () -> {
                        try { piecesJointes.modifierDescription(id, demande == null ? null : demande.description); }
                        catch (SQLException | SecurityException ex) { throw new RouteOperationException(ex); }
                        return null;
                    });
                    e.getResponseHeaders().set("Cache-Control", "no-store");
                    e.sendResponseHeaders(204, -1);
                } catch (SecurityException ex) { erreur(e, 401, "Session invalide ou accès non autorisé."); }
                catch (RouteOperationException ex) {
                    if (ex.getCause() instanceof SecurityException) erreur(e, 403, "Modification non autorisée.");
                    else erreur(e, 503, "Service temporairement indisponible.");
                } catch (IllegalArgumentException ex) { erreur(e, 400, "Description invalide."); }
                catch (SQLException ex) { erreur(e, 503, "Service temporairement indisponible."); }
                return;
            }
            if ("DELETE".equals(method)) {
                try {
                    authentification.requetesAuthentifiees().executer(token, () -> {
                        try { piecesJointes.supprimer(id); }
                        catch (SQLException | IOException | SecurityException ex) { throw new RouteOperationException(ex); }
                        return null;
                    });
                    e.getResponseHeaders().set("Cache-Control", "no-store");
                    e.sendResponseHeaders(204, -1);
                } catch (SecurityException ex) { erreur(e, 401, "Session invalide ou accès non autorisé."); }
                catch (RouteOperationException ex) {
                    if (ex.getCause() instanceof SecurityException) erreur(e, 403, "Suppression non autorisée.");
                    else if (ex.getCause() instanceof IllegalArgumentException) erreur(e, 404, "Pièce jointe introuvable.");
                    else erreur(e, 503, "Service temporairement indisponible.");
                } catch (IllegalArgumentException ex) {
                    erreur(e, 404, "Pièce jointe introuvable.");
                } catch (SQLException ex) { erreur(e, 503, "Service temporairement indisponible."); }
                return;
            }
            e.getResponseHeaders().set("Allow", "GET, PATCH, DELETE");
            erreur(e, 405, "Méthode HTTP non autorisée.");
        }
    }

    private static PieceJointeDto dto(PieceJointe p) {
        return new PieceJointeDto(p.getId(), p.getNomFichier(), p.getTypeFichier() == null ? null : p.getTypeFichier().name(),
                p.getDateAjout() == null ? null : p.getDateAjout().toString(), p.getDescription(),
                p.getCategoriePieceJointe() == null ? null : p.getCategoriePieceJointe().name(),
                p.getSignalement() == null ? null : p.getSignalement().getId(),
                p.getIntervention() == null ? null : p.getIntervention().getId(),
                p.getAuteur() == null ? null : p.getAuteur().getId());
    }

    private void erreur(HttpExchange e, int status, String message) throws IOException { repondre(e, status, new ServeurHttpBackend.ReponseErreur(message)); }
    private void repondre(HttpExchange e, int status, Object value) throws IOException {
        byte[] bytes = json.writeValueAsBytes(value);
        e.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        e.sendResponseHeaders(status, bytes.length);
        try (var out = e.getResponseBody()) { out.write(bytes); }
    }
    private static String bearer(HttpExchange e) {
        String v=e.getRequestHeaders().getFirst("Authorization");
        return v==null || v.length()<7 || !v.regionMatches(true,0,"Bearer ",0,7) || v.substring(7).isBlank() ? null : v.substring(7).trim();
    }
    private static String mediaType(HttpExchange e) {
        String v=e.getRequestHeaders().getFirst("Content-Type");
        return v==null ? "" : v.toLowerCase(Locale.ROOT).split(";",2)[0].trim();
    }
    private static long identifiant(String s) {
        try { long id = Long.parseLong(s); return id > 0 ? id : -1; }
        catch (NumberFormatException ex) { return -1; }
    }
    private static String requiredHeader(String v, String name) {
        if (v==null || v.isBlank() || v.length()>512 || v.indexOf('\r')>=0 || v.indexOf('\n')>=0) throw new IllegalArgumentException(name+" obligatoire.");
        return v.trim();
    }
    private static long parseLength(String s) throws IOException {
        try { long n=Long.parseLong(s); if(n<0) throw new NumberFormatException(); return n; }
        catch(NumberFormatException ex) { throw new IOException("Content-Length invalide.",ex); }
    }
    private static String disposition(String name) {
        String ascii = name.replaceAll("[^A-Za-z0-9._-]", "_");
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"" + (ascii.isBlank() ? "download" : ascii) + "\"; filename*=UTF-8''" + encoded;
    }
    private static long lireLimiteFichier() {
        String value=System.getenv("CIVITRACK_STORAGE_MAX_FILE_BYTES");
        if(value==null || value.isBlank()) return 10L*1024*1024;
        try { long n=Long.parseLong(value.trim()); return n>0 ? n : 10L*1024*1024; }
        catch(NumberFormatException ex) { return 10L*1024*1024; }
    }
    private record PieceJointeDto(long id, String nomFichier, String type, String dateAjout,
                                  String description, String categorie, Long signalementId,
                                  Long interventionId, Long auteurId) { }
    private record CreationPieceJointe(long id) { }
    public static final class DescriptionDemande { public String description; public DescriptionDemande() { } }
    private static final class FichierTropGrandException extends IOException {
        FichierTropGrandException() { super("Fichier trop volumineux."); }
    }
    private static final class RouteOperationException extends RuntimeException {
        RouteOperationException(Throwable cause) { super(cause); }
    }
    private static final class LimitingInputStream extends FilterInputStream {
        private final long limit; private long count;
        LimitingInputStream(InputStream in, long limit) { super(in); this.limit=limit; }
        @Override public int read() throws IOException {
            int value=super.read(); if(value>=0 && ++count>limit) throw new FichierTropGrandException(); return value;
        }
        @Override public int read(byte[] b,int off,int len) throws IOException {
            if (b == null) throw new NullPointerException("Buffer obligatoire.");
            if (off < 0 || len < 0 || len > b.length - off) throw new IndexOutOfBoundsException();
            if (len == 0) return 0;
            int n=super.read(b,off,(int)Math.min(len, Math.max(1,limit-count+1)));
            if(n>0 && (count+=n)>limit) throw new FichierTropGrandException(); return n;
        }
    }
}
