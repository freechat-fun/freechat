package fun.freechat.service.chat.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmotionStateEngineTest {

    private static final double EPS = 1e-6;
    private final EmotionStateEngine engine = new EmotionStateEngine();

    @Test
    void matchesPythonReferenceStateEngineWithin1e6() {
        RoleProfileConfig role = RoleProfileCatalog.resolve(RoleProfileCatalog.DIRECT_SENSITIVE_ID);

        // Turn 1: strong positive after 14h silence
        StimulusDelta stim1 = new StimulusDelta(
                0.60, -0.20, 0.50, 0.30, -0.40, 0.45, List.of("warm_positive_cue"), 0.92, EncodeStatus.OK);
        StateTransitionSnapshot snap1 =
                engine.step("s1", 1, role, role.baseline(), stim1, 14.0, Instant.parse("2027-01-01T00:00:00Z"), null);
        EmotionStateEngine.SelfRegulationResult post1 = engine.applySelfRegulation(role, snap1, false);

        assertEquals(0.34335390820286826, snap1.stateAfterDecay().attachmentGap(), EPS);
        assertEquals(0.7882194034411283, snap1.stateFastAfter().dopamine(), EPS);
        assertEquals(0.186831883239661, snap1.stateFastAfter().cortisol(), EPS);
        assertEquals(0.8027181384709786, snap1.stateFastAfter().oxytocin(), EPS);
        assertEquals(0.8098141384709786, snap1.stateAfter().oxytocin(), EPS);
        assertEquals(0.16295, snap1.relationalAfter().bondIntimacy(), EPS);
        assertEquals(0.158758, snap1.relationalAfter().guardedness(), EPS);
        assertEquals(0.042576, snap1.relationalAfter().romanticPull(), EPS);
        assertEquals(0.007096, snap1.relationalOxytocinBoost(), EPS);
        assertEquals(0.0601743146810593, snap1.tensionEnergy(), EPS);
        assertEquals(HormoneKey.DOPAMINE, snap1.primaryImbalanceKey());
        assertEquals(DriveCode.AMPLIFY_RESONANCE, snap1.activeDriveCode());
        assertEquals(BoundaryGuardLevel.OPEN, snap1.boundaryGuardLevel());
        assertEquals(0.0, post1.catharsisRelief(), EPS);
        assertEquals(snap1.stateFastAfter().oxytocin(), post1.postReplyState().oxytocin(), EPS);

        // Turn 2: harsh friction after 2h -> DEFEND_BOUNDARY & catharsis
        StimulusDelta stim2 = new StimulusDelta(
                -0.70,
                0.80,
                -0.50,
                0.60,
                0.45,
                -0.75,
                List.of("harsh_friction_cue", "sarcasm_or_passive_aggression"),
                0.95,
                EncodeStatus.OK);
        StateTransitionSnapshot snap2 = engine.step(
                "s1",
                2,
                role,
                post1.postReplyState(),
                stim2,
                2.0,
                Instant.parse("2027-01-01T02:00:00Z"),
                snap1.relationalAfter());
        EmotionStateEngine.SelfRegulationResult post2 = engine.applySelfRegulation(role, snap2, false);
        EmotionStateEngine.SelfRegulationResult post2Blocked = engine.applySelfRegulation(role, snap2, true);

        assertEquals(0.728759892110047, snap2.stateAfterDecay().dopamine(), EPS);
        assertEquals(0.6437144660048928, snap2.stateFastAfter().cortisol(), EPS);
        assertEquals(0.3557621438554473, snap2.stateAfter().oxytocin(), EPS);
        assertEquals(0.159081, snap2.relationalAfter().bondIntimacy(), EPS);
        assertEquals(0.219763, snap2.relationalAfter().guardedness(), EPS);
        assertEquals(0.040024, snap2.relationalAfter().romanticPull(), EPS);
        assertEquals(0.005776, snap2.relationalOxytocinBoost(), EPS);
        assertEquals(0.6792622885519244, snap2.tensionEnergy(), EPS);
        assertEquals(HormoneKey.CORTISOL, snap2.primaryImbalanceKey());
        assertEquals(DriveCode.DEFEND_BOUNDARY, snap2.activeDriveCode());
        assertEquals(BoundaryGuardLevel.FIRM_BOUNDARY, snap2.boundaryGuardLevel());

        // Normal catharsis relieves cortisol by -0.10
        assertEquals(0.5437144660048928, post2.postReplyState().cortisol(), EPS);
        assertEquals(-0.10, post2.catharsisRelief(), EPS);
        // Safety-intercepted turn forbids catharsis relief
        assertEquals(0.6437144660048928, post2Blocked.postReplyState().cortisol(), EPS);
        assertEquals(0.0, post2Blocked.catharsisRelief(), EPS);
    }

    @Test
    void silenceGraceBoundaryIsC0Continuous() {
        RoleProfileConfig role = RoleProfileCatalog.defaultProfile();
        EmotionVector start = new EmotionVector(0.50, 0.24, 0.60, 0.46, 0.55, 0.68);
        double grace = role.silenceGraceHours();
        EmotionVector justBefore = engine.applyTimeDynamics(role, start, grace - 1e-5, 0.30);
        EmotionVector exact = engine.applyTimeDynamics(role, start, grace, 0.30);
        EmotionVector justAfter = engine.applyTimeDynamics(role, start, grace + 1e-5, 0.30);

        assertEquals(exact.attachmentGap(), justBefore.attachmentGap(), 1e-4);
        assertEquals(exact.attachmentGap(), justAfter.attachmentGap(), 1e-4);
        assertTrue(justAfter.attachmentGap() >= exact.attachmentGap());
    }

    @Test
    void neutralStimulusHasZeroSlowLedgerSelfExcitation() {
        RoleProfileConfig role = RoleProfileCatalog.defaultProfile();
        RelationalLedgerVector before = new RelationalLedgerVector(0.42, 0.25, 0.18);
        StimulusDelta neutral = StimulusDelta.neutral(EncodeStatus.OK);
        EmotionStateEngine.RelationalStepResult res = engine.stepRelationalLedger(role, before, neutral);
        assertEquals(before, res.relationalAfter());
    }

    @Test
    void highGuardednessUpgradesOpenBoundaryToMildTension() {
        RoleProfileConfig role = RoleProfileCatalog.defaultProfile();
        RelationalLedgerVector scarred = new RelationalLedgerVector(0.40, 0.65, 0.05);
        StateTransitionSnapshot snap = engine.step(
                "s2", 5, role, role.baseline(), StimulusDelta.neutral(EncodeStatus.OK), 1.0, Instant.now(), scarred);
        assertEquals(DriveCode.BASELINE_EASY, snap.activeDriveCode());
        assertEquals(BoundaryGuardLevel.MILD_TENSION, snap.boundaryGuardLevel());
    }
}
