package service.stockage;

import model.enums.TypeFichier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Stockage privé local pour le projet universitaire CiviTrack.
 *
 * Les manifestes sont persistés en fichiers Properties pour éviter une
 * dépendance de sérialisation supplémentaire. Les clés sont générées ici.
 * Les opérations de manifeste utilisent un mutex local bref. Le verrou de
 * tentative est un FileLock persistant sur le volume, partagé entre processus.
 */
public final class DiskStockagePrive implements StockagePrive {
    private static final String MANIFEST_SUFFIX = ".properties";
    private final Path root;
    private final Path temporaryRoot;
    private final Path finalRoot;
    private final Path manifestsRoot;
    private final Path locksRoot;
    private final Duration dureeLease;
    private final long tailleMaximaleParFichier;
    private final int nombreMaximalFichiers;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, ReentrantLock> verrous = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, java.util.concurrent.atomic.AtomicBoolean> tentativesVerrouillees = new ConcurrentHashMap<>();

    public DiskStockagePrive(Path root, Duration dureeLease,
                             long tailleMaximaleParFichier, int nombreMaximalFichiers) throws IOException {
        this(root, dureeLease, tailleMaximaleParFichier, nombreMaximalFichiers, Clock.systemUTC());
    }

    DiskStockagePrive(Path root, Duration dureeLease, long tailleMaximaleParFichier,
                      int nombreMaximalFichiers, Clock clock) throws IOException {
        if (root == null || dureeLease == null || clock == null
                || dureeLease.isZero() || dureeLease.isNegative()
                || tailleMaximaleParFichier <= 0 || nombreMaximalFichiers <= 0) {
            throw new IllegalArgumentException("Configuration du stockage privé invalide.");
        }
        this.root = creerRepertoireSansLiens(root);
        protegerRepertoire(this.root);
        this.temporaryRoot = this.root.resolve("tmp");
        this.finalRoot = this.root.resolve("final");
        this.manifestsRoot = this.root.resolve("manifests");
        this.locksRoot = this.root.resolve("locks");
        this.dureeLease = dureeLease;
        this.tailleMaximaleParFichier = tailleMaximaleParFichier;
        this.nombreMaximalFichiers = nombreMaximalFichiers;
        this.clock = clock;
        creerRepertoireSansLiens(temporaryRoot);
        creerRepertoireSansLiens(finalRoot);
        creerRepertoireSansLiens(manifestsRoot);
        creerRepertoireSansLiens(locksRoot);
        protegerRepertoire(temporaryRoot);
        protegerRepertoire(finalRoot);
        protegerRepertoire(manifestsRoot);
        protegerRepertoire(locksRoot);
        verifierRepertoirePrive(temporaryRoot);
        verifierRepertoirePrive(finalRoot);
        verifierRepertoirePrive(manifestsRoot);
        verifierRepertoirePrive(locksRoot);
    }

    @Override
    public ManifesteFichier preparer(UUID idOperation, UUID idTentative,
                                     String proprietaire, List<FichierEntrant> fichiers) throws IOException {
        if (idOperation == null || idTentative == null || proprietaire == null || proprietaire.isBlank()
                || fichiers == null || fichiers.isEmpty() || fichiers.size() > nombreMaximalFichiers
                || fichiers.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Paramètres de préparation invalides.");
        }

        List<EntreeManifesteFichier> plan = new ArrayList<>();
        for (int i = 0; i < fichiers.size(); i++) {
            FichierEntrant entrant = fichiers.get(i);
            String nomInterne = (i + 1) + "-" + UUID.randomUUID() + ".bin";
            plan.add(new EntreeManifesteFichier(
                    entrant.nomOriginal(), entrant.type(),
                    "tmp/" + idTentative + "/" + nomInterne,
                    "final/" + idTentative + "/" + nomInterne,
                    0, "0".repeat(64)));
        }

        ReentrantLock lock = verrou(idTentative);
        lock.lock();
        try {
            Path manifestPath = cheminManifeste(idTentative);
            if (Files.exists(manifestPath, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Une tentative portant cet identifiant existe déjà.");
            }
            Instant now = clock.instant();
            ManifesteFichier initial = new ManifesteFichier(
                    idOperation, idTentative, proprietaire,
                    EtatManifesteFichier.PREPARATION_EN_COURS,
                    now, now, now.plus(dureeLease), plan);
            enregistrer(initial); // Tous les chemins attendus sont persistés avant la première copie.
        } finally {
            lock.unlock();
        }

        try (SurveillanceLeaseStockage heartbeat =
                     SurveillanceLeaseStockage.demarrer(this, idTentative, intervalleHeartbeat())) {
            Files.createDirectory(dossierTentative(temporaryRoot, idTentative));
            Files.createDirectory(dossierTentative(finalRoot, idTentative));

            for (int i = 0; i < fichiers.size(); i++) {
                heartbeat.verifierSante();
                EntreeManifesteFichier entreePlanifiee = plan.get(i);
                Path destination = resoudreCle(entreePlanifiee.cleTemporaire());
                Copie copie;
                try (InputStream input = fichiers.get(i).contenu()) {
                    copie = copierEtCalculer(input, destination);
                }

                plan.set(i, new EntreeManifesteFichier(
                        entreePlanifiee.nomOriginal(), entreePlanifiee.type(),
                        entreePlanifiee.cleTemporaire(), entreePlanifiee.cleFinale(),
                        copie.taille(), copie.sha256()));

                lock.lock();
                try {
                    ManifesteFichier courant = lire(idTentative);
                    Instant maj = clock.instant();
                    enregistrer(new ManifesteFichier(
                            courant.idOperation(), courant.idTentative(), courant.proprietaire(),
                            EtatManifesteFichier.PREPARATION_EN_COURS,
                            courant.creeLe(), maj, maj.plus(dureeLease), plan));
                } finally {
                    lock.unlock();
                }
            }

            heartbeat.verifierSante();
            lock.lock();
            try {
                ManifesteFichier courant = lire(idTentative);
                Instant maj = clock.instant();
                ManifesteFichier prepare = new ManifesteFichier(
                        courant.idOperation(), courant.idTentative(), courant.proprietaire(),
                        EtatManifesteFichier.PREPARE,
                        courant.creeLe(), maj, maj.plus(dureeLease), plan);
                enregistrer(prepare);
                return prepare;
            } finally {
                lock.unlock();
            }
        } catch (IOException | RuntimeException e) {
            // Le manifeste initial contient déjà les chemins, même si une copie est interrompue.
            throw e;
        }
    }

    @Override
    public java.util.Optional<VerrouTentative> essayerVerrouillerTentative(UUID idTentative) throws IOException {
        Objects.requireNonNull(idTentative, "Identifiant de tentative obligatoire.");
        ReentrantLock mutex = verrou(idTentative);
        mutex.lock();
        FileChannel channel = null;
        FileLock fileLock = null;
        try {
            java.util.concurrent.atomic.AtomicBoolean detenu =
                    tentativesVerrouillees.computeIfAbsent(idTentative, ignored -> new java.util.concurrent.atomic.AtomicBoolean());
            if (!detenu.compareAndSet(false, true)) return java.util.Optional.empty();
            Path lockPath = locksRoot.resolve(idTentative + ".lock");
            channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
            try {
                fileLock = channel.tryLock();
            } catch (OverlappingFileLockException dejaVerrouille) {
                fileLock = null;
            }
            if (fileLock == null) {
                detenu.set(false);
                channel.close();
                return java.util.Optional.empty();
            }
            FileChannel canalDetenu = channel;
            FileLock verrouDetenu = fileLock;
            Thread proprietaire = Thread.currentThread();
            java.util.concurrent.atomic.AtomicBoolean ferme = new java.util.concurrent.atomic.AtomicBoolean();
            return java.util.Optional.of(new VerrouTentative() {
                @Override public UUID idTentative() { return idTentative; }
                @Override public void close() {
                    if (Thread.currentThread() != proprietaire) {
                        throw new IllegalStateException("Le verrou doit être libéré par le thread qui l'a acquis.");
                    }
                    ReentrantLock mutexLiberation = verrou(idTentative);
                    mutexLiberation.lock();
                    try {
                        if (!ferme.compareAndSet(false, true)) return;
                        try {
                            verrouDetenu.release();
                        } catch (IOException e) {
                            throw new IllegalStateException("Impossible de libérer le verrou de tentative.", e);
                        } finally {
                            try { canalDetenu.close(); }
                            catch (IOException e) {
                                throw new IllegalStateException("Impossible de fermer le canal du verrou.", e);
                            } finally {
                                detenu.set(false);
                                tentativesVerrouillees.remove(idTentative, detenu);
                            }
                        }
                    } finally {
                        mutexLiberation.unlock();
                    }
                }
            });
        } catch (IOException | RuntimeException e) {
            java.util.concurrent.atomic.AtomicBoolean detenu = tentativesVerrouillees.get(idTentative);
            if (detenu != null) detenu.set(false);
            if (fileLock != null && fileLock.isValid()) try { fileLock.release(); } catch (IOException ignored) { }
            if (channel != null && channel.isOpen()) try { channel.close(); } catch (IOException ignored) { }
            throw e;
        } finally {
            mutex.unlock();
        }
    }

    @Override
    public List<UUID> listerTentatives() throws IOException {
        List<UUID> ids = new ArrayList<>();
        try (var fichiers = Files.list(manifestsRoot)) {
            for (Path fichier : fichiers.filter(p -> p.getFileName().toString().endsWith(MANIFEST_SUFFIX)).toList()) {
                String nom = fichier.getFileName().toString();
                String valeur = nom.substring(0, nom.length() - MANIFEST_SUFFIX.length());
                try { ids.add(UUID.fromString(valeur)); }
                catch (IllegalArgumentException e) {
                    throw new IOException("Nom de manifeste invalide : " + nom, e);
                }
            }
        }
        return List.copyOf(ids);
    }

    @Override
    public ManifesteFichier lireManifeste(UUID idTentative) throws IOException {
        return avecVerrou(idTentative, manifeste -> manifeste);
    }

    @Override
    public Duration intervalleHeartbeat() {
        Duration intervalle = dureeLease.dividedBy(3);
        return intervalle.toMillis() <= 0 ? Duration.ofMillis(1) : intervalle;
    }

    @Override
    public ManifesteFichier renouvelerLease(UUID idTentative) throws IOException {
        return avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() == EtatManifesteFichier.COMMIT_INCERTAIN) {
                throw new IOException("Une lease ne peut pas être renouvelée pendant une réconciliation.");
            }
            verifierLeaseActive(manifeste);
            Instant now = clock.instant();
            ManifesteFichier renouvele = copier(manifeste, manifeste.etat(), now, now.plus(dureeLease));
            enregistrer(renouvele);
            return renouvele;
        });
    }

    @Override
    public ManifesteFichier verifierLease(UUID idTentative) throws IOException {
        return avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() == EtatManifesteFichier.COMMIT_INCERTAIN) {
                throw new IOException("La tentative doit être réconciliée avant toute reprise.");
            }
            verifierLeaseActive(manifeste);
            return manifeste;
        });
    }

    @Override
    public ManifesteFichier verifierLeaseEtVerrou(UUID idTentative) throws IOException {
        java.util.concurrent.atomic.AtomicBoolean detenu = tentativesVerrouillees.get(idTentative);
        if (detenu == null || !detenu.get()) {
            throw new IOException("Le verrou exclusif de la tentative n'est pas détenu par ce processus.");
        }
        return verifierLease(idTentative);
    }

    @Override
    public ManifesteFichier promouvoir(UUID idTentative) throws IOException {
        return avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() != EtatManifesteFichier.PREPARE
                    && manifeste.etat() != EtatManifesteFichier.PROMOTION_EN_COURS) {
                throw new IOException("La tentative n'est pas dans un état promouvable.");
            }
            verifierLeaseActive(manifeste);
            ManifesteFichier promotion = copier(manifeste, EtatManifesteFichier.PROMOTION_EN_COURS,
                    clock.instant(), clock.instant().plus(dureeLease));
            enregistrer(promotion);
            for (EntreeManifesteFichier entree : promotion.fichiers()) {
                Path source = resoudreCle(entree.cleTemporaire());
                Path destination = resoudreCle(entree.cleFinale());
                if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
                    verifierEmpreinte(destination, entree);
                    if (Files.exists(source, LinkOption.NOFOLLOW_LINKS)) {
                        verifierEmpreinte(source, entree);
                        Files.delete(source);
                    }
                    continue;
                }
                verifierEmpreinte(source, entree);
                try {
                    Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    throw new IOException("Le système de fichiers ne supporte pas le déplacement atomique.", e);
                }
            }
            return promotion;
        });
    }

    @Override
    public ManifesteFichier marquerCommitIncertain(UUID idTentative) throws IOException {
        return avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() != EtatManifesteFichier.PROMOTION_EN_COURS) {
                throw new IOException("Seule une tentative promue peut avoir un COMMIT incertain.");
            }
            ManifesteFichier incertain = copier(manifeste, EtatManifesteFichier.COMMIT_INCERTAIN,
                    clock.instant(), manifeste.leaseExpireLe());
            enregistrer(incertain);
            return incertain;
        });
    }

    @Override
    public void reconcilierApresLecturePrimaire(UUID idTentative, List<String> cheminsEnBase,
                                                  List<String> cheminsReferencesExternes) throws IOException {
        Objects.requireNonNull(cheminsEnBase, "Les chemins SQL sont obligatoires.");
        Objects.requireNonNull(cheminsReferencesExternes, "Les références externes sont obligatoires.");
        avecVerrou(idTentative, manifeste -> {
            java.util.Set<String> cheminsManifeste = manifeste.fichiers().stream()
                    .map(EntreeManifesteFichier::cleFinale)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            java.util.Set<String> cheminsPersistes = cheminsEnBase.stream()
                    .map(chemin -> Objects.requireNonNull(chemin, "Chemin SQL nul."))
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            if (cheminsReferencesExternes.stream().anyMatch(cheminsManifeste::contains)) {
                throw new IOException("Un fichier de la tentative est référencé par une autre ligne PieceJointe ; manifeste conservé.");
            }

            if (!cheminsManifeste.equals(cheminsPersistes)) {
                boolean intersection = cheminsManifeste.stream().anyMatch(cheminsPersistes::contains);
                if (intersection) {
                    throw new IOException("Correspondance partielle ou ambiguë : manifeste conservé.");
                }
                supprimerFichiersManifestes(manifeste);
                return null;
            }

            for (EntreeManifesteFichier entree : manifeste.fichiers()) {
                if (entree.tailleOctets() <= 0) {
                    throw new IOException("Métadonnées de copie incomplètes malgré une ligne SQL.");
                }
                Path temporaire = resoudreCle(entree.cleTemporaire());
                Path finale = resoudreCle(entree.cleFinale());
                boolean tempPresent = Files.exists(temporaire, LinkOption.NOFOLLOW_LINKS);
                boolean finalPresent = Files.exists(finale, LinkOption.NOFOLLOW_LINKS);
                if (finalPresent) verifierEmpreinte(finale, entree);
                if (tempPresent) verifierEmpreinte(temporaire, entree);
                if (!finalPresent && tempPresent) {
                    try {
                        Files.move(temporaire, finale, StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException e) {
                        throw new IOException("Promotion atomique impossible pendant la réconciliation.", e);
                    }
                    finalPresent = true;
                }
                if (!finalPresent) {
                    throw new IOException("Fichier référencé en base absent du stockage privé.");
                }
                if (tempPresent) Files.deleteIfExists(temporaire);
            }
            supprimerDossierVide(dossierTentative(temporaryRoot, idTentative));
            verifierContenuDeclare(dossierTentative(finalRoot, idTentative),
                    cheminsFinals(manifeste));
            Files.deleteIfExists(cheminManifeste(idTentative));
            return null;
        });
    }

    /**
     * Supprime un fichier final isolé après que la suppression de ses métadonnées
     * a été confirmée par COMMIT. La clé doit pointer strictement sous final/.
     */
    @Override
    public InputStream ouvrirFichierFinal(String cleFinale) throws IOException {
        Objects.requireNonNull(cleFinale, "La clé finale est obligatoire.");
        Path fichier = resoudreCle(cleFinale);
        Path baseFinale = finalRoot.toAbsolutePath().normalize();
        Path normalise = fichier.toAbsolutePath().normalize();
        if (!normalise.startsWith(baseFinale) || normalise.equals(baseFinale)) {
            throw new IOException("La lecture est limitée aux fichiers finaux privés.");
        }
        Path courant = baseFinale;
        for (Path segment : baseFinale.relativize(normalise)) {
            courant = courant.resolve(segment);
            if (Files.isSymbolicLink(courant)) {
                throw new IOException("Lien symbolique interdit dans le stockage privé.");
            }
        }
        if (!Files.isRegularFile(normalise, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Fichier privé introuvable.");
        }
        return Files.newInputStream(normalise, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
    }

    public void supprimerFichierFinal(String cleFinale) throws IOException {
        Objects.requireNonNull(cleFinale, "La clé finale est obligatoire.");
        Path fichier = resoudreCle(cleFinale);
        Path baseFinale = finalRoot.toAbsolutePath().normalize();
        if (!fichier.toAbsolutePath().normalize().startsWith(baseFinale)
                || fichier.toAbsolutePath().normalize().equals(baseFinale)) {
            throw new IOException("La suppression est limitée aux fichiers finaux.");
        }
        Path parent = fichier.getParent();
        if (parent == null || Files.isSymbolicLink(parent)
                || Files.isSymbolicLink(fichier)) {
            throw new IOException("Lien symbolique interdit pour la suppression.");
        }
        Files.deleteIfExists(fichier);
        supprimerDossierVide(parent);
    }

    @Override
    public void abandonner(UUID idTentative) throws IOException {
        avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() == EtatManifesteFichier.COMMIT_INCERTAIN) {
                throw new IOException("Nettoyage interdit : le résultat du COMMIT doit être réconcilié.");
            }
            supprimerFichiersManifestes(manifeste);
            return null;
        });
    }

    @Override
    public void finaliser(UUID idTentative) throws IOException {
        avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() != EtatManifesteFichier.PROMOTION_EN_COURS) {
                throw new IOException(
                        "Finalisation interdite : un COMMIT incertain doit d'abord être réconcilié.");
            }
            for (EntreeManifesteFichier entree : manifeste.fichiers()) {
                if (entree.tailleOctets() <= 0) {
                    throw new IOException("Une entrée non copiée ne peut pas être finalisée.");
                }
                Path finalFile = resoudreCle(entree.cleFinale());
                verifierEmpreinte(finalFile, entree);
                supprimerSiPresent(resoudreCle(entree.cleTemporaire()));
            }
            supprimerDossierVide(dossierTentative(temporaryRoot, idTentative));
            verifierContenuDeclare(dossierTentative(finalRoot, idTentative),
                    cheminsFinals(manifeste));
            Files.delete(cheminManifeste(idTentative));
            return null;
        });
    }


    @Override
    public void reconcilierCommitIncertain(UUID idTentative, boolean commitConfirme) throws IOException {
        avecVerrou(idTentative, manifeste -> {
            if (manifeste.etat() != EtatManifesteFichier.COMMIT_INCERTAIN) {
                throw new IOException("La tentative n'est pas en état COMMIT_INCERTAIN.");
            }
            if (!commitConfirme) {
                supprimerFichiersManifestes(manifeste);
                return null;
            }
            for (EntreeManifesteFichier entree : manifeste.fichiers()) {
                if (entree.tailleOctets() <= 0) {
                    throw new IOException("Une entrée non copiée ne peut pas être réconciliée comme validée.");
                }
                Path temporaire = resoudreCle(entree.cleTemporaire());
                Path finale = resoudreCle(entree.cleFinale());
                verifierEmpreinte(finale, entree);
                supprimerSiPresent(temporaire);
            }
            supprimerDossierVide(dossierTentative(temporaryRoot, idTentative));
            verifierContenuDeclare(dossierTentative(finalRoot, idTentative),
                    cheminsFinals(manifeste));
            Files.delete(cheminManifeste(idTentative));
            return null;
        });
    }

    private Copie copierEtCalculer(InputStream input, Path destination) throws IOException {
        MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException("SHA-256 indisponible.", e); }
        long total = 0;
        byte[] buffer = new byte[8192];
        try (OutputStream output = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW)) {
            int lus;
            while ((lus = input.read(buffer)) != -1) {
                total += lus;
                if (total > tailleMaximaleParFichier) {
                    throw new IOException("La taille maximale autorisée par fichier est dépassée.");
                }
                digest.update(buffer, 0, lus);
                output.write(buffer, 0, lus);
            }
        } catch (IOException e) {
            Files.deleteIfExists(destination);
            throw e;
        }
        if (total == 0) {
            Files.deleteIfExists(destination);
            throw new IOException("Les fichiers vides ne sont pas acceptés.");
        }
        return new Copie(total, HexFormat.of().formatHex(digest.digest()));
    }

    private void enregistrer(ManifesteFichier m) throws IOException {
        Properties p = new Properties();
        p.setProperty("operation", m.idOperation().toString());
        p.setProperty("tentative", m.idTentative().toString());
        p.setProperty("proprietaire", encoder(m.proprietaire()));
        p.setProperty("etat", m.etat().name());
        p.setProperty("cree", m.creeLe().toString());
        p.setProperty("heartbeat", m.heartbeatLe().toString());
        p.setProperty("lease", m.leaseExpireLe().toString());
        p.setProperty("nombre", Integer.toString(m.fichiers().size()));
        for (int i = 0; i < m.fichiers().size(); i++) {
            EntreeManifesteFichier f = m.fichiers().get(i);
            String prefix = "fichier." + i + ".";
            p.setProperty(prefix + "nom", encoder(f.nomOriginal()));
            p.setProperty(prefix + "type", f.type().name());
            p.setProperty(prefix + "tmp", f.cleTemporaire());
            p.setProperty(prefix + "final", f.cleFinale());
            p.setProperty(prefix + "taille", Long.toString(f.tailleOctets()));
            p.setProperty(prefix + "sha256", f.empreinteSha256());
        }
        Path target = cheminManifeste(m.idTentative());
        Path staging = Files.createTempFile(manifestsRoot, m.idTentative() + ".", ".writing");
        try {
            try (OutputStream out = Files.newOutputStream(
                    staging, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                p.store(out, "CiviTrack private file manifest");
            }
            try {
                Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                throw new IOException("Le système de fichiers ne supporte pas la sauvegarde atomique du manifeste.", e);
            }
        } finally {
            Files.deleteIfExists(staging);
        }
    }

    private ManifesteFichier lire(UUID id) throws IOException {
        Path path = cheminManifeste(id);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)) {
            throw new IOException("Manifeste introuvable ou invalide.");
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) { p.load(in); }
        try {
            int count = Integer.parseInt(p.getProperty("nombre"));
            List<EntreeManifesteFichier> entries = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String k = "fichier." + i + ".";
                entries.add(new EntreeManifesteFichier(decoder(p.getProperty(k + "nom")),
                        TypeFichier.valueOf(p.getProperty(k + "type")), p.getProperty(k + "tmp"),
                        p.getProperty(k + "final"), Long.parseLong(p.getProperty(k + "taille")),
                        p.getProperty(k + "sha256")));
            }
            return new ManifesteFichier(UUID.fromString(p.getProperty("operation")), id,
                    decoder(p.getProperty("proprietaire")), EtatManifesteFichier.valueOf(p.getProperty("etat")),
                    Instant.parse(p.getProperty("cree")), Instant.parse(p.getProperty("heartbeat")),
                    Instant.parse(p.getProperty("lease")), entries);
        } catch (RuntimeException e) {
            throw new IOException("Le manifeste est corrompu.", e);
        }
    }

    private <T> T avecVerrou(UUID id, Operation<T> operation) throws IOException {
        if (id == null) throw new IllegalArgumentException("Identifiant de tentative obligatoire.");
        ReentrantLock lock = verrou(id);
        lock.lock();
        try { return operation.appliquer(lire(id)); }
        finally { lock.unlock(); }
    }

    private ReentrantLock verrou(UUID id) { return verrous.computeIfAbsent(id, ignored -> new ReentrantLock()); }
    private void verifierLeaseActive(ManifesteFichier m) throws IOException {
        if (!m.leaseActive(clock.instant())) throw new IOException("La lease de la tentative a expiré.");
    }
    private ManifesteFichier copier(ManifesteFichier m, EtatManifesteFichier etat, Instant heartbeat, Instant lease) {
        return new ManifesteFichier(m.idOperation(), m.idTentative(), m.proprietaire(), etat,
                m.creeLe(), heartbeat, lease, m.fichiers());
    }
    private Path cheminManifeste(UUID id) { return manifestsRoot.resolve(id + MANIFEST_SUFFIX); }
    private Path dossierTentative(Path base, UUID id) throws IOException {
        Path p = base.resolve(id.toString()).normalize();
        if (!p.startsWith(base)) throw new IOException("Clé de tentative invalide.");
        return p;
    }
    private Path resoudreCle(String cle) throws IOException {
        Path relative = Path.of(cle);
        if (relative.isAbsolute() || relative.normalize().startsWith("..") || cle.contains(String.valueOf((char) 92))
                || cle.contains(":")) throw new IOException("Clé de stockage invalide.");
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) throw new IOException("Clé hors du stockage privé.");
        Path parent = resolved.getParent();
        if (parent != null && Files.exists(parent, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(parent))
            throw new IOException("Lien symbolique interdit dans le stockage.");
        return resolved;
    }
    private static void protegerRepertoire(Path repertoire) throws IOException {
        try {
            Files.setPosixFilePermissions(repertoire, java.util.EnumSet.of(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        } catch (UnsupportedOperationException ignored) {
            // Les ACL de la plateforme (notamment Windows) restent la référence.
        }
    }

    private static Path creerRepertoireSansLiens(Path repertoire) throws IOException {
        Path absolu = repertoire.toAbsolutePath().normalize();
        Path courant = absolu.getRoot();
        if (courant == null) throw new IOException("Racine de stockage invalide.");
        for (Path composant : absolu) {
            courant = courant.resolve(composant);
            if (Files.exists(courant, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(courant)
                        || !Files.isDirectory(courant, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Le chemin de stockage contient un lien symbolique ou un fichier.");
                }
            } else {
                Files.createDirectory(courant);
            }
        }
        return absolu.toRealPath(LinkOption.NOFOLLOW_LINKS);
    }

    private void verifierRepertoirePrive(Path path) throws IOException {
        if (Files.isSymbolicLink(path) || !path.toRealPath(LinkOption.NOFOLLOW_LINKS).startsWith(root))
            throw new IOException("Répertoire de stockage non sûr.");
    }
    private void verifierEmpreinte(Path path, EntreeManifesteFichier entree) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)
                || Files.size(path) != entree.tailleOctets()) throw new IOException("Fichier absent ou taille incohérente.");
        try (InputStream in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
            if (!HexFormat.of().formatHex(digest.digest()).equalsIgnoreCase(entree.empreinteSha256()))
                throw new IOException("Empreinte SHA-256 incohérente.");
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private void supprimerSiPresent(Path path) throws IOException {
        if (Files.isSymbolicLink(path)) throw new IOException("Suppression d'un lien symbolique refusée.");
        Files.deleteIfExists(path);
    }
    private java.util.Set<Path> cheminsFinals(ManifesteFichier manifeste) throws IOException {
        java.util.Set<Path> chemins = new java.util.HashSet<>();
        for (EntreeManifesteFichier entree : manifeste.fichiers()) {
            chemins.add(resoudreCle(entree.cleFinale()));
        }
        return chemins;
    }

    /** Supprime exclusivement les clés listées dans le manifeste, puis les dossiers s'ils sont vides. */
    private void supprimerFichiersManifestes(ManifesteFichier manifeste) throws IOException {
        for (EntreeManifesteFichier entree : manifeste.fichiers()) {
            supprimerSiPresent(resoudreCle(entree.cleTemporaire()));
            supprimerSiPresent(resoudreCle(entree.cleFinale()));
        }
        supprimerDossierVide(dossierTentative(temporaryRoot, manifeste.idTentative()));
        supprimerDossierVide(dossierTentative(finalRoot, manifeste.idTentative()));
        Files.deleteIfExists(cheminManifeste(manifeste.idTentative()));
    }

    /** Refuse de finaliser si un fichier non déclaré subsiste dans le dossier. */
    private void verifierContenuDeclare(Path dossier, java.util.Set<Path> cheminsAttendus) throws IOException {
        if (!Files.exists(dossier, LinkOption.NOFOLLOW_LINKS)) return;
        if (Files.isSymbolicLink(dossier) || !Files.isDirectory(dossier, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Dossier de tentative non sûr.");
        }
        try (var enfants = Files.list(dossier)) {
            for (Path enfant : enfants.toList()) {
                if (!cheminsAttendus.contains(enfant.toAbsolutePath().normalize())) {
                    throw new IOException("Fichier non déclaré dans le manifeste ; conservation de la tentative.");
                }
            }
        }
    }

    private void supprimerDossierVide(Path path) throws IOException {
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) return;
        if (Files.isSymbolicLink(path) || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Dossier de tentative non sûr.");
        }
        try (var entries = Files.list(path)) {
            if (entries.findAny().isPresent()) {
                throw new IOException("Le dossier contient des fichiers non déclarés ; manifeste conservé.");
            }
        }
        Files.deleteIfExists(path);
    }
    private static String encoder(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    private static String decoder(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }
    private record Copie(long taille, String sha256) { }
    @FunctionalInterface private interface Operation<T> { T appliquer(ManifesteFichier m) throws IOException; }
}
