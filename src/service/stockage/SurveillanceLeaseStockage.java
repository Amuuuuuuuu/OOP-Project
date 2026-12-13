package service.stockage;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Renouvelle périodiquement le heartbeat d'une tentative pendant une opération longue.
 * L'appelant doit vérifier l'état avant toute étape irréversible et fermer cette
 * surveillance avant de libérer le verrou de tentative.
 */
public final class SurveillanceLeaseStockage implements AutoCloseable {
    private final ScheduledExecutorService planificateur;
    private final AtomicReference<IOException> erreur = new AtomicReference<>();

    private SurveillanceLeaseStockage(StockagePrive stockage, UUID idTentative, Duration intervalle) {
        ThreadFactoryNommage factory = new ThreadFactoryNommage(idTentative);
        this.planificateur = Executors.newSingleThreadScheduledExecutor(factory);
        long millis = Math.max(1, intervalle.toMillis());
        // Renouvellement synchrone initial : la préparation ne dépend pas du
        // délai de démarrage du scheduler pour prolonger sa première lease.
        try {
            stockage.renouvelerLease(idTentative);
        } catch (IOException | RuntimeException e) {
            erreur.set(new IOException("Impossible d'initialiser le heartbeat de la tentative "
                    + idTentative + ".", e));
        }
        planificateur.scheduleAtFixedRate(() -> {
            if (erreur.get() != null) return;
            try {
                stockage.renouvelerLease(idTentative);
            } catch (IOException | RuntimeException e) {
                erreur.compareAndSet(null, new IOException(
                        "Le heartbeat de la tentative " + idTentative + " a échoué.", e));
            }
        }, millis, millis, TimeUnit.MILLISECONDS);
    }

    public static SurveillanceLeaseStockage demarrer(
            StockagePrive stockage, UUID idTentative, Duration intervalle) {
        Objects.requireNonNull(stockage, "Le stockage est obligatoire.");
        Objects.requireNonNull(idTentative, "L'identifiant de tentative est obligatoire.");
        Objects.requireNonNull(intervalle, "L'intervalle est obligatoire.");
        if (intervalle.isZero() || intervalle.isNegative() || intervalle.toMillis() <= 0) {
            throw new IllegalArgumentException("L'intervalle de heartbeat doit être positif.");
        }
        return new SurveillanceLeaseStockage(stockage, idTentative, intervalle);
    }

    /** Interrompt le traitement métier si un renouvellement précédent a échoué. */
    public void verifierSante() throws IOException {
        IOException failure = erreur.get();
        if (failure != null) throw failure;
    }

    @Override
    public void close() {
        planificateur.shutdownNow();
        try {
            if (!planificateur.awaitTermination(2, TimeUnit.SECONDS)) {
                erreur.compareAndSet(null, new IOException("Le thread de heartbeat ne s'est pas arrêté à temps."));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            erreur.compareAndSet(null, new IOException("Arrêt du heartbeat interrompu.", e));
        }
    }

    private static final class ThreadFactoryNommage implements java.util.concurrent.ThreadFactory {
        private final UUID id;
        private ThreadFactoryNommage(UUID id) { this.id = id; }
        @Override public Thread newThread(Runnable task) {
            Thread thread = new Thread(task, "civitrack-lease-" + id);
            thread.setDaemon(true);
            return thread;
        }
    }
}
