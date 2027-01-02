package fun.freechat.service.chat.emotion;

import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Stateless mathematical engine governing 6-dim fast artificial hormone dynamics and
 * 3-dim zero-decay slow relational ledger, ported with &lt; 1e-6 parity from Python
 * {@code hemo.core.state_engine.StateEngine}.
 */
@Component
public class EmotionStateEngine {

    private static final Set<HormoneKey> POSITIVE_BIAS_KEYS =
            Set.of(HormoneKey.DOPAMINE, HormoneKey.OXYTOCIN, HormoneKey.SELF_WORTH);
    private static final Set<HormoneKey> AVERSIVE_KEYS = Set.of(HormoneKey.CORTISOL, HormoneKey.ATTACHMENT_GAP);

    public record RelationalStepResult(RelationalLedgerVector relationalAfter, Map<String, Double> relationalDelta) {}

    public record SelfRegulationResult(EmotionVector postReplyState, double catharsisRelief) {}

    public EmotionVector applyTimeDynamics(
            RoleProfileConfig role, EmotionVector statePrev, double hoursSinceLastTurn, Double bondIntimacy) {
        double dt = Math.max(0.0, hoursSinceLastTurn);
        double silenceScale = 1.0;
        if (bondIntimacy != null) {
            double ref = role.relationalSensitivity().silenceBondReference();
            silenceScale = clip(bondIntimacy / ref, 0.15, 1.0);
        }

        EnumMap<HormoneKey, Double> out = new EnumMap<>(HormoneKey.class);
        for (HormoneKey key : HormoneKey.values()) {
            double lo = role.boundLow(key);
            double hi = role.boundHigh(key);
            double halfLife = role.decayHalfLife(key);
            double prev = statePrev.get(key);
            double base = role.baseline().get(key);

            if (key != HormoneKey.ATTACHMENT_GAP) {
                double decayed = base + (prev - base) * Math.pow(2.0, -dt / halfLife);
                out.put(key, clip(decayed, lo, hi));
            } else {
                double grace = role.silenceGraceHours();
                double dtDecay = Math.min(dt, grace);
                double sGrace = base + (prev - base) * Math.pow(2.0, -dtDecay / halfLife);
                if (dt <= grace) {
                    out.put(key, clip(sGrace, lo, hi));
                } else {
                    double excess = dt - grace;
                    double effRate = role.silenceAttachmentRate() * silenceScale;
                    double val = hi - (hi - sGrace) * Math.exp(-effRate * excess);
                    out.put(key, clip(val, lo, hi));
                }
            }
        }
        return EmotionVector.fromEnumMap(out);
    }

    public RelationalStepResult stepRelationalLedger(
            RoleProfileConfig role, RelationalLedgerVector relationalBefore, StimulusDelta stimulus) {
        RelationalSensitivityConfig cfg = role.relationalSensitivity();
        double conf = stimulus.confidence();
        Set<String> sigs = Set.copyOf(stimulus.observedSignals());

        double dDop = stimulus.dopamineDelta() * conf;
        double dCor = stimulus.cortisolDelta() * conf;
        double dOxy = stimulus.oxytocinDelta() * conf;
        double dAro = stimulus.arousalDelta() * conf;
        double dGap = stimulus.attachmentGapDelta() * conf;
        double dSw = stimulus.selfWorthDelta() * conf;

        double hasWarm = sigs.contains("warm_positive_cue") ? 1.0 : 0.0;
        double hasApology = sigs.contains("apology_repair_cue") ? 1.0 : 0.0;
        double hasHarsh = sigs.contains("harsh_friction_cue") ? 1.0 : 0.0;
        double hasSarcasm = sigs.contains("sarcasm_or_passive_aggression") ? 1.0 : 0.0;
        double hasBrush = sigs.contains("casual_brush_off") ? 1.0 : 0.0;

        double bPrev = relationalBefore.bondIntimacy();
        double gPrev = relationalBefore.guardedness();
        double pPrev = relationalBefore.romanticPull();

        // 1. bond_intimacy
        double uBPos =
                0.45 * Math.max(0.0, dOxy) + 0.30 * Math.max(0.0, dDop) + 0.25 * Math.max(0.0, dSw) + 0.20 * hasApology;
        double uBNeg = 0.45 * Math.max(0.0, dCor) + 0.35 * Math.max(0.0, -dSw) + 0.20 * hasHarsh;
        double bNext = clip(bPrev + cfg.bondPos() * (1.0 - bPrev) * uBPos - cfg.bondNeg() * bPrev * uBNeg, 0.0, 0.98);

        // 2. guardedness
        double uGPos = 0.45 * Math.max(0.0, dCor)
                + 0.30 * Math.max(0.0, -dSw)
                + 0.25 * Math.max(hasHarsh, hasSarcasm)
                + 0.15 * hasBrush;
        double lowFriction = dCor <= 0.05 ? 1.0 : 0.0;
        double uGNeg = lowFriction * (0.50 * hasApology + 0.45 * Math.max(0.0, dOxy) + 0.25 * Math.max(0.0, dSw));
        double gNext = clip(gPrev + cfg.guardPos() * (1.0 - gPrev) * uGPos - cfg.guardNeg() * gPrev * uGNeg, 0.0, 0.98);

        // 3. romantic_pull
        double readiness = clip((bPrev - cfg.romanticBondFloor()) / 0.55, 0.15, 1.0);
        double guardGate = Math.max(0.0, 1.0 - cfg.romanticGuardInhibition() * gPrev);
        double calmGate = dCor <= 0.10 ? 1.0 : 0.0;
        double uPPos = readiness
                * guardGate
                * calmGate
                * (0.45 * Math.max(0.0, dOxy)
                        + 0.30 * Math.max(0.0, dDop)
                        + 0.25 * Math.max(0.0, dAro)
                        + 0.15 * hasWarm);
        double uPNeg = 0.50 * Math.max(0.0, dCor)
                + 0.35 * Math.max(0.0, dGap)
                + 0.30 * Math.max(0.0, -dOxy)
                + 0.25 * Math.max(hasHarsh, hasBrush);
        double pNext =
                clip(pPrev + cfg.romanticPos() * (1.0 - pPrev) * uPPos - cfg.romanticNeg() * pPrev * uPNeg, 0.0, 0.98);

        RelationalLedgerVector relAfter = new RelationalLedgerVector(round6(bNext), round6(gNext), round6(pNext));
        Map<String, Double> relDelta = new LinkedHashMap<>();
        relDelta.put("bond_intimacy", round6(relAfter.bondIntimacy() - relationalBefore.bondIntimacy()));
        relDelta.put("guardedness", round6(relAfter.guardedness() - relationalBefore.guardedness()));
        relDelta.put("romantic_pull", round6(relAfter.romanticPull() - relationalBefore.romanticPull()));
        return new RelationalStepResult(relAfter, relDelta);
    }

    public EmotionVector applyStimulus(RoleProfileConfig role, EmotionVector stateTime, StimulusDelta stimulus) {
        EnumMap<HormoneKey, Double> out = new EnumMap<>(HormoneKey.class);
        double kDamp = role.dampingK();
        double cap = role.maxSingleTurnDelta();

        for (HormoneKey key : HormoneKey.values()) {
            double lo = role.boundLow(key);
            double hi = role.boundHigh(key);
            double cur = stateTime.get(key);
            double u = role.sensitivity().get(key) * stimulus.deltaFor(key) * stimulus.confidence();
            double delta = u >= 0.0 ? (hi - cur) * Math.tanh(kDamp * u) : (cur - lo) * Math.tanh(kDamp * u);
            delta = clip(delta, -cap, cap);
            out.put(key, clip(cur + delta, lo, hi));
        }
        return EmotionVector.fromEnumMap(out);
    }

    public double computeEnergy(EmotionVector state, RoleProfileConfig role) {
        double eqTerm = 0.0;
        for (HormoneKey key : HormoneKey.values()) {
            double diff = state.get(key) - role.baseline().get(key);
            double weight = (AVERSIVE_KEYS.contains(key) && diff > 0.0) ? 1.3 : 1.0;
            eqTerm += weight * diff * diff;
        }
        double biasTerm = 0.0;
        for (HormoneKey key : POSITIVE_BIAS_KEYS) {
            biasTerm += role.positiveBiasWeights().get(key)
                    * Math.max(0.0, state.get(key) - role.baseline().get(key));
        }
        return eqTerm - biasTerm;
    }

    public record DriveRouting(DriveCode driveCode, BoundaryGuardLevel guardLevel) {}

    public DriveRouting routeDrive(
            EmotionVector statePrev, EmotionVector stateAfter, StimulusDelta stimulus, Map<HormoneKey, Double> drift) {
        if (stateAfter.cortisol() >= 0.72 || drift.get(HormoneKey.SELF_WORTH) <= -0.25) {
            return new DriveRouting(DriveCode.DEFEND_BOUNDARY, BoundaryGuardLevel.FIRM_BOUNDARY);
        }
        if (drift.get(HormoneKey.ATTACHMENT_GAP) >= 0.25 && drift.get(HormoneKey.CORTISOL) >= 0.12) {
            return new DriveRouting(DriveCode.VENT_FATIGUE, BoundaryGuardLevel.MILD_TENSION);
        }
        if (stimulus.cortisolDelta() <= -0.10
                && statePrev.cortisol() >= 0.45
                && stateAfter.oxytocin() >= statePrev.oxytocin()) {
            return new DriveRouting(DriveCode.SOFTEN_RECONCILE, BoundaryGuardLevel.OPEN);
        }
        if (drift.get(HormoneKey.DOPAMINE) >= 0.20
                && drift.get(HormoneKey.OXYTOCIN) >= 0.15
                && stateAfter.cortisol() < 0.35) {
            return new DriveRouting(DriveCode.AMPLIFY_RESONANCE, BoundaryGuardLevel.OPEN);
        }
        if (drift.get(HormoneKey.ATTACHMENT_GAP) >= 0.22) {
            return new DriveRouting(DriveCode.SEEK_CONNECTION, BoundaryGuardLevel.MILD_TENSION);
        }
        if (stateAfter.arousal() <= 0.30 && stateAfter.cortisol() >= 0.35) {
            return new DriveRouting(DriveCode.QUIET_COOLDOWN, BoundaryGuardLevel.MILD_TENSION);
        }
        return new DriveRouting(DriveCode.BASELINE_EASY, BoundaryGuardLevel.OPEN);
    }

    public StateTransitionSnapshot step(
            String chatId,
            int turnIndex,
            RoleProfileConfig role,
            EmotionVector stateBefore,
            StimulusDelta stimulus,
            double hoursSinceLastTurn,
            Instant timestampUtc,
            RelationalLedgerVector relationalBefore) {
        double dt = Math.max(0.0, hoursSinceLastTurn);
        Instant ts = timestampUtc != null ? timestampUtc : Instant.now();
        RelationalLedgerVector relPrev = relationalBefore != null ? relationalBefore : role.initialRelational();

        EmotionVector stateAfterDecay = applyTimeDynamics(role, stateBefore, dt, relPrev.bondIntimacy());
        EmotionVector stateFast = applyStimulus(role, stateAfterDecay, stimulus);

        RelationalStepResult relStep = stepRelationalLedger(role, relPrev, stimulus);
        RelationalLedgerVector relAfter = relStep.relationalAfter();

        RelationalSensitivityConfig cfg = role.relationalSensitivity();
        double bondGain = relAfter.bondIntimacy() - role.initialRelational().bondIntimacy();
        double oxyBoost = cfg.oxytocinBoostWeight() * bondGain * (1.0 - 0.65 * relAfter.guardedness())
                + cfg.romanticOxytocinWeight() * relAfter.romanticPull() * (1.0 - 0.70 * relAfter.guardedness());
        oxyBoost = round6(clip(oxyBoost, -0.35, 0.35));

        Map<HormoneKey, Double> fastMap = stateFast.asEnumMap();
        if (Math.abs(oxyBoost) > 1e-6) {
            fastMap.put(
                    HormoneKey.OXYTOCIN,
                    clip(
                            fastMap.get(HormoneKey.OXYTOCIN) + oxyBoost,
                            role.boundLow(HormoneKey.OXYTOCIN),
                            role.boundHigh(HormoneKey.OXYTOCIN)));
        }
        EmotionVector stateAfter = EmotionVector.fromEnumMap(fastMap);

        EnumMap<HormoneKey, Double> drift = new EnumMap<>(HormoneKey.class);
        HormoneKey primaryKey = HormoneKey.DOPAMINE;
        double maxAbsDrift = -1.0;
        for (HormoneKey key : HormoneKey.values()) {
            double d = round6(stateAfter.get(key) - role.baseline().get(key));
            drift.put(key, d);
            double absD = Math.abs(d);
            if (absD > maxAbsDrift) {
                maxAbsDrift = absD;
                primaryKey = key;
            }
        }

        double tensionEnergy = computeEnergy(stateAfter, role);
        DriveRouting routing = routeDrive(stateBefore, stateAfter, stimulus, drift);
        BoundaryGuardLevel guardLevel = routing.guardLevel();
        if (relAfter.guardedness() >= 0.55 && guardLevel == BoundaryGuardLevel.OPEN) {
            guardLevel = BoundaryGuardLevel.MILD_TENSION;
        }

        return new StateTransitionSnapshot(
                chatId,
                turnIndex,
                ts,
                dt,
                role.roleId(),
                stateBefore,
                stateAfterDecay,
                stimulus,
                stateFast,
                stateAfter,
                drift,
                tensionEnergy,
                primaryKey,
                routing.driveCode(),
                guardLevel,
                relPrev,
                relAfter,
                relStep.relationalDelta(),
                oxyBoost);
    }

    public SelfRegulationResult applySelfRegulation(
            RoleProfileConfig role, StateTransitionSnapshot snapshot, boolean safetyIntercepted) {
        EmotionVector baseFast = snapshot.stateFastAfter() != null ? snapshot.stateFastAfter() : snapshot.stateAfter();
        if (safetyIntercepted) {
            return new SelfRegulationResult(baseFast, 0.0);
        }
        if (snapshot.activeDriveCode() != DriveCode.VENT_FATIGUE
                && snapshot.activeDriveCode() != DriveCode.DEFEND_BOUNDARY) {
            return new SelfRegulationResult(baseFast, 0.0);
        }
        double excessCortisol = baseFast.cortisol() - role.baseline().cortisol();
        if (excessCortisol <= 0.0) {
            return new SelfRegulationResult(baseFast, 0.0);
        }
        double relief = -Math.min(role.catharsisMaxRelief(), 0.25 * excessCortisol);
        double loCort = role.boundLow(HormoneKey.CORTISOL);
        double newCort = Math.max(loCort, baseFast.cortisol() + relief);
        double actualRelief = newCort - baseFast.cortisol();

        Map<HormoneKey, Double> updated = baseFast.asEnumMap();
        updated.put(HormoneKey.CORTISOL, newCort);
        return new SelfRegulationResult(EmotionVector.fromEnumMap(updated), actualRelief);
    }

    private static double clip(double val, double lo, double hi) {
        return Math.max(lo, Math.min(hi, val));
    }

    private static double round6(double val) {
        return Math.round(val * 1_000_000.0) / 1_000_000.0;
    }
}
