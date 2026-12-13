import model.enums.CanalNotification;
import model.enums.StatutIntervention;
import model.enums.StatutSignalement;
import model.geographie.ZoneGeographique;
import model.intervention.Affectation;
import model.intervention.Intervention;
import model.signalement.Contestation;
import model.signalement.Signalement;
import model.utilisateur.Citoyen;
import model.utilisateur.Administrateur;
import model.utilisateur.Agent;
import model.intervention.Service;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

/** Lightweight regression tests; no external test framework is required. */
public final class ModelValidationTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        testSignalementTransitions();
        testSignalementDuplicateConsistency();
        testAnonymousTrackingCodeIsTransient();
        testZoneHierarchyRejectsCycles();
        testZoneChildrenReplacementIsAtomic();
        testInterventionLifecycle();
        testAffectationClosure();
        testContestationDecision();
        testDecimalAndPointConstraints();
        testCitizenNotificationDefaults();
        testCollectionEncapsulation();
        testCommentaireContentValidation();
        testSignalementCitizenLink();
        testAgentRequiresService();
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

    private static void testSignalementDuplicateConsistency() {
        Signalement duplicate = new Signalement();
        expect(IllegalStateException.class,
                () -> duplicate.changerStatut(StatutSignalement.DOUBLON),
                "a report cannot become a duplicate without an original");

        Signalement original = new Signalement();
        duplicate.marquerCommeDoublon(original);
        check(duplicate.getStatut() == StatutSignalement.DOUBLON,
                "marking a duplicate updates its status");
        check(duplicate.getSignalementOriginal() == original,
                "marking a duplicate associates its original atomically");

        Signalement secondDuplicate = new Signalement();
        expect(IllegalArgumentException.class,
                () -> secondDuplicate.marquerCommeDoublon(duplicate),
                "a duplicate cannot be used as another duplicate's original");
        check(secondDuplicate.getStatut() == StatutSignalement.EN_ATTENTE_VALIDATION
                        && secondDuplicate.getSignalementOriginal() == null,
                "failed duplicate operation leaves the report unchanged");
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

    private static void testZoneChildrenReplacementIsAtomic() {
        ZoneGeographique parent = new ZoneGeographique();
        ZoneGeographique existingChild = new ZoneGeographique();
        ZoneGeographique candidate = new ZoneGeographique();
        existingChild.setParent(parent);

        ArrayList<ZoneGeographique> invalidChildren = new ArrayList<>();
        invalidChildren.add(candidate);
        invalidChildren.add(null);

        expect(IllegalArgumentException.class, () -> parent.setEnfants(invalidChildren),
                "invalid child list rejected before mutation");
        check(parent.getEnfants().size() == 1 && parent.getEnfants().contains(existingChild),
                "existing children preserved after failed replacement");
        check(existingChild.getParent() == parent && candidate.getParent() == null,
                "parent links unchanged after failed replacement");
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
        check(i.getStatut() == StatutIntervention.ANNULEE, "in-progress intervention can be cancelled after work is recorded");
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

    private static void testCitizenNotificationDefaults() {
        Citoyen citoyen = new Citoyen();
        check(citoyen.isNotificationsInApp(), "in-app notifications default to true like SQL");
        check(!citoyen.isNotificationsEmail(), "email notifications default to false like SQL");
        check(!citoyen.isNotificationsSMS(), "SMS notifications default to false like SQL");
        check(!citoyen.accepteCanal(null), "null notification channel is rejected safely");
        check(citoyen.accepteCanal(CanalNotification.APPLICATION), "in-app channel enabled by default");
    }


    private static void testSignalementCitizenLink() {
        Signalement signalement = new Signalement();
        Citoyen citoyen = new Citoyen();
        signalement.setCitoyenLie(citoyen);
        check(signalement.getCitoyenLie() == citoyen,
                "signalement citizen association uses the citoyenLie model role");
    }



    private static void testCollectionEncapsulation() {
        Citoyen citoyen = new Citoyen();
        ArrayList<Signalement> source = new ArrayList<>();
        Signalement signalement = new Signalement();
        source.add(signalement);
        citoyen.setSignalements(source);
        source.clear();
        check(citoyen.getSignalements().size() == 1,
                "citizen copies collection input on assignment");

        ArrayList<Signalement> exposed = citoyen.getSignalements();
        exposed.clear();
        check(citoyen.getSignalements().size() == 1,
                "citizen does not expose its internal collection");

        Signalement parent = new Signalement();
        ArrayList<model.signalement.Commentaire> commentaires = new ArrayList<>();
        commentaires.add(new model.signalement.Commentaire());
        parent.setCommentaires(commentaires);
        commentaires.clear();
        check(parent.getCommentaires().size() == 1,
                "signalement copies collection input on assignment");
        parent.getCommentaires().clear();
        check(parent.getCommentaires().size() == 1,
                "signalement does not expose its internal collection");

        Service service = new Service();
        ArrayList<Agent> agents = new ArrayList<>();
        agents.add(new Agent());
        service.setEmployes(new ArrayList<>(agents));
        agents.clear();
        check(service.getEmployes().size() == 1,
                "service stores an independent collection copy");
        service.getEmployes().clear();
        check(service.getEmployes().size() == 1,
                "service getter returns an independent collection copy");
    }

    private static void testCommentaireContentValidation() {
        model.signalement.Commentaire commentaire = new model.signalement.Commentaire();
        commentaire.setContenu("  Commentaire valide  ");
        check("Commentaire valide".equals(commentaire.getContenu()),
                "comment content is trimmed");
        expect(IllegalArgumentException.class, () -> commentaire.setContenu("  "),
                "blank comment content rejected");
        expect(IllegalArgumentException.class, () -> commentaire.modifierContenu(null),
                "null edited comment content rejected");
    }

    private static void testAgentRequiresService() {
        Agent agent = new Agent();
        expect(IllegalArgumentException.class, () -> agent.setService(null),
                "agent cannot be detached from its required service");
        Service service = new Service();
        agent.setService(service);
        check(agent.getService() == service, "agent can be attached to a service");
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
