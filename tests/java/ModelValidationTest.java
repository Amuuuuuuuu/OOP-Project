import model.enums.StatutIntervention;
import model.enums.StatutSignalement;
import model.geographie.ZoneGeographique;
import model.intervention.Affectation;
import model.intervention.Intervention;
import model.signalement.Contestation;
import model.signalement.Signalement;
import model.utilisateur.Citoyen;
import model.utilisateur.Administrateur;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Lightweight regression tests; no external test framework is required. */
public final class ModelValidationTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        testSignalementTransitions();
        testAnonymousTrackingCodeIsTransient();
        testZoneHierarchyRejectsCycles();
        testInterventionLifecycle();
        testAffectationClosure();
        testContestationDecision();
        testDecimalAndPointConstraints();
        System.out.println("Java model tests passed: " + assertions + " assertions.");
    }

    private static void testSignalementTransitions() {
        Signalement s = new Signalement();
        check(s.getStatut() == StatutSignalement.EN_ATTENTE_VALIDATION, "initial status");
        s.valider();
        check(s.getStatut() == StatutSignalement.VALIDE, "validation transition");
        expect(IllegalStateException.class,
                () -> s.changerStatut(StatutSignalement.REJETE), "invalid transition rejected");
        s.changerStatut(StatutSignalement.AFFECTE_AU_SERVICE_COMPETENT);
        s.changerStatut(StatutSignalement.RESOLU);
        s.changerStatut(StatutSignalement.VALIDE);
        check(s.getStatut() == StatutSignalement.VALIDE, "accepted contestation revalidates report");
    }

    private static void testAnonymousTrackingCodeIsTransient() throws Exception {
        Field field = Signalement.class.getDeclaredField("codeSuivi");
        check(Modifier.isTransient(field.getModifiers()), "tracking code excluded from Java serialization");
        Signalement s = new Signalement();
        expect(IllegalStateException.class, () -> s.setCodeSuivi("secret"), "registered report cannot receive anonymous code");
        s.setCreeAnonymement(true);
        s.setCodeSuivi("temporary-secret");
        check("temporary-secret".equals(s.getCodeSuivi()), "anonymous code available in memory");
    }

    private static void testZoneHierarchyRejectsCycles() {
        ZoneGeographique a = new ZoneGeographique();
        ZoneGeographique b = new ZoneGeographique();
        ZoneGeographique c = new ZoneGeographique();
        b.setParent(a);
        c.setParent(b);
        check(a.getEnfants().contains(b), "parent-child relation synchronized");
        expect(IllegalArgumentException.class, () -> a.setParent(c), "indirect cycle rejected");
        expect(IllegalArgumentException.class, () -> a.setParent(a), "self-parent rejected");
        c.setParent(null);
        check(c.getParent() == null && !b.getEnfants().contains(c), "detaching child synchronized");
    }

    private static void testInterventionLifecycle() {
        Intervention i = new Intervention();
        expect(IllegalArgumentException.class, () -> i.setDureeEstimee(0), "zero estimated duration rejected");
        expect(IllegalArgumentException.class, () -> i.setDureeEstimee(-1), "negative estimated duration rejected");
        i.setDureeEstimee(60);
        i.setDateProgrammation(LocalDateTime.now().plusDays(1));
        i.demarrerIntervention();
        check(i.getStatut() == StatutIntervention.EN_COURS, "intervention starts");
        expect(IllegalStateException.class, i::terminerIntervention, "cannot finish without work description");
        expect(IllegalStateException.class, () -> i.annulerIntervention("Météo"),
                "cannot cancel in-progress work without recording partial work");
        i.enregistrerTravaux("Réparation partielle", null);
        i.annulerIntervention("Intervention interrompue");
        check(i.getStatut() == StatutIntervention.ANNULEE, "in-progress intervention can be cancelled after recording work");
        expect(IllegalStateException.class, i::demarrerIntervention, "cancelled intervention cannot restart");

        Intervention second = new Intervention();
        second.reporterIntervention(LocalDateTime.now().plusDays(2));
        check(second.getStatut() == StatutIntervention.REPORTEE, "rescheduling preserves reported status");
        second.demarrerIntervention();
        second.enregistrerTravaux("Travaux terminés", "Contrôle effectué");
        second.terminerIntervention();
        check(second.getStatut() == StatutIntervention.TERMINEE, "intervention can finish after work is recorded");
    }

    private static void testAffectationClosure() {
        Affectation a = new Affectation();
        expect(IllegalArgumentException.class, () -> a.cloturerAffectation(null), "null closure date rejected");
        a.cloturerAffectation(LocalDateTime.now().plusSeconds(1));
        check(!a.estActive(), "closed assignment inactive");
        expect(IllegalStateException.class,
                () -> a.cloturerAffectation(LocalDateTime.now().plusSeconds(2)), "double closure rejected");
    }

    private static void testContestationDecision() {
        Contestation c = new Contestation();
        expect(IllegalStateException.class, () -> c.accepter("Décision sans admin"), "decision requires administrator");
        Administrateur decisionnaire = new Administrateur();
        c.setAdministrateurDecision(decisionnaire);
        expect(IllegalArgumentException.class, () -> c.accepter(" "), "empty decision rejected");
        c.accepter("Réexamen accepté");
        check(c.estTraitee(), "contestation treated");
        expect(IllegalStateException.class, () -> c.setAdministrateurDecision(new Administrateur()), "decision administrator cannot be replaced");
        expect(IllegalStateException.class, () -> c.rejeter("Décision différente"), "second decision rejected");
    }

    private static void testDecimalAndPointConstraints() {
        Signalement s = new Signalement();
        s.setLatitude(new BigDecimal("36.800123456"));
        check(s.getLatitude().compareTo(new BigDecimal("36.8001235")) == 0, "latitude stored at SQL scale 7");
        expect(IllegalArgumentException.class, () -> s.setLongitude(new BigDecimal("181")), "longitude outside SQL check rejected");

        Citoyen citoyen = new Citoyen();
        citoyen.setRayonNotification(new BigDecimal("12.345"));
        check(citoyen.getRayonNotification().compareTo(new BigDecimal("12.35")) == 0, "notification radius stored at SQL scale 2");
        expect(IllegalArgumentException.class, () -> citoyen.setRayonNotification(new BigDecimal("-1")), "negative radius rejected");
        expect(IllegalArgumentException.class, () -> citoyen.setPoints(-1), "negative citizen points rejected");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> expected, Runnable action, String message) {
        assertions++;
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw new AssertionError(message + ": unexpected " + actual, actual);
        }
        throw new AssertionError(message + ": expected " + expected.getSimpleName());
    }
}
