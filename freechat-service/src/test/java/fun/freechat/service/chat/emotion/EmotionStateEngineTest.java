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
        java.util.EnumMap<HormoneKey, Double> halfLife = new java.util.EnumMap<>(HormoneKey.class);
        halfLife.put(HormoneKey.DOPAMINE, 6.0);
        halfLife.put(HormoneKey.CORTISOL, 10.0);
        halfLife.put(HormoneKey.OXYTOCIN, 18.0);
        halfLife.put(HormoneKey.AROUSAL, 4.0);
        halfLife.put(HormoneKey.ATTACHMENT_GAP, 12.0);
        halfLife.put(HormoneKey.SELF_WORTH, 16.0);
        java.util.EnumMap<HormoneKey, Double> boundsLow = new java.util.EnumMap<>(HormoneKey.class);
        for (HormoneKey key : HormoneKey.values()) {
            boundsLow.put(key, 0.05);
        }
        java.util.EnumMap<HormoneKey, Double> boundsHigh = new java.util.EnumMap<>(HormoneKey.class);
        boundsHigh.put(HormoneKey.DOPAMINE, 0.95);
        boundsHigh.put(HormoneKey.CORTISOL, 0.88);
        boundsHigh.put(HormoneKey.OXYTOCIN, 0.95);
        boundsHigh.put(HormoneKey.AROUSAL, 0.95);
        boundsHigh.put(HormoneKey.ATTACHMENT_GAP, 0.90);
        boundsHigh.put(HormoneKey.SELF_WORTH, 0.95);
        RoleProfileConfig role = new RoleProfileConfig(
                "direct_sensitive",
                "Direct & Sensitive",
                new EmotionVector(0.50, 0.24, 0.60, 0.46, 0.30, 0.68),
                new SensitivityVector(1.10, 1.25, 1.15, 1.00, 1.35, 1.20),
                new RelationalLedgerVector(0.15, 0.16, 0.04),
                new RelationalSensitivityConfig(0.032, 0.030, 0.090, 0.025, 0.035, 0.065, 0.22, 0.12, 0.40, 0.15, 0.85),
                new EmotionVector(0.20, 0.00, 0.25, 0.05, 0.00, 0.15),
                halfLife,
                6.0,
                0.025,
                1.25,
                0.45,
                0.10,
                boundsLow,
                boundsHigh);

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

    @Test
    void personalityPresetsDifferentiateBondWarmupAndGuardednessDynamics() {
        RoleProfileConfig upbeat = RoleProfileCatalog.resolve(RoleProfileCatalog.UPBEAT_EXTROVERT_ID);
        RoleProfileConfig slowBurn = RoleProfileCatalog.resolve(RoleProfileCatalog.SLOW_BURN_ID);
        RoleProfileConfig calm = RoleProfileCatalog.resolve(RoleProfileCatalog.CALM_RESTRAINED_ID);
        RoleProfileConfig sensitive = RoleProfileCatalog.resolve(RoleProfileCatalog.SENSITIVE_GUARDED_ID);

        RelationalLedgerVector start = new RelationalLedgerVector(0.30, 0.25, 0.10);
        StimulusDelta warmStimulus = new StimulusDelta(
                0.5,
                0.0,
                0.6,
                0.3,
                -0.2,
                0.4,
                List.of("warm_positive_cue", "apology_repair_cue"),
                0.9,
                EncodeStatus.OK);
        StimulusDelta harshStimulus =
                new StimulusDelta(-0.3, 0.7, -0.4, 0.5, 0.2, -0.5, List.of("harsh_friction_cue"), 0.9, EncodeStatus.OK);

        var upbeatWarm =
                engine.stepRelationalLedger(upbeat, start, warmStimulus).relationalAfter();
        var slowBurnWarm =
                engine.stepRelationalLedger(slowBurn, start, warmStimulus).relationalAfter();
        assertTrue(upbeatWarm.bondIntimacy() > slowBurnWarm.bondIntimacy());

        var sensitiveHurt =
                engine.stepRelationalLedger(sensitive, start, harshStimulus).relationalAfter();
        var calmHurt = engine.stepRelationalLedger(calm, start, harshStimulus).relationalAfter();
        var slowBurnHurt =
                engine.stepRelationalLedger(slowBurn, start, harshStimulus).relationalAfter();
        assertTrue(sensitiveHurt.guardedness() > calmHurt.guardedness());
        assertTrue(slowBurnHurt.bondIntimacy() > sensitiveHurt.bondIntimacy());

        var sensitiveRepaired =
                engine.stepRelationalLedger(sensitive, start, warmStimulus).relationalAfter();
        assertTrue(upbeatWarm.guardedness() < sensitiveRepaired.guardedness());
    }
}
