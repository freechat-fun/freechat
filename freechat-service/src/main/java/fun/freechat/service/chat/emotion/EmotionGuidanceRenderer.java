package fun.freechat.service.chat.emotion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Dual renderer producing:
 * <ul>
 *   <li>{@link #renderPromptGuidance}: full natural-language internal guidance injected transiently
 *       into the current turn's request overlay.</li>
 *   <li>{@link #renderDisplayExplanation}: sanitized user-facing explanation stripped of internal
 *       prompt instructions/headers/delivery rules, exposed in Web UI and Telegram {@code /emotion}.</li>
 * </ul>
 */
@Component
public class EmotionGuidanceRenderer {

    private final EmotionGuidanceBundleLoader bundles;

    public EmotionGuidanceRenderer(EmotionGuidanceBundleLoader bundles) {
        this.bundles = bundles;
    }

    public String renderPromptGuidance(StateTransitionSnapshot snapshot, EmotionGuidanceLang lang) {
        EmotionGuidanceLang eff = lang != null ? lang : EmotionGuidanceLang.EN;
        List<String> lines = new ArrayList<>();
        lines.add(bundles.get(eff, "header"));
        lines.addAll(renderCoreBodyLines(snapshot, eff));
        lines.add(bundles.get(eff, "deliveryRule"));
        return String.join("\n", lines);
    }

    public String renderDisplayExplanation(StateTransitionSnapshot snapshot, EmotionGuidanceLang lang) {
        EmotionGuidanceLang eff = lang != null ? lang : EmotionGuidanceLang.EN;
        return String.join("\n", renderCoreBodyLines(snapshot, eff));
    }

    public String renderInitialDisplayExplanation(EmotionGuidanceLang lang) {
        EmotionGuidanceLang eff = lang != null ? lang : EmotionGuidanceLang.EN;
        return bundles.get(eff, "initialDisplayExplanation");
    }

    public String summarizeOverallStimulus(StimulusDelta delta, EmotionGuidanceLang lang) {
        EmotionGuidanceLang eff = lang != null ? lang : EmotionGuidanceLang.EN;
        double posScore = delta.dopamineDelta()
                + delta.oxytocinDelta()
                + delta.selfWorthDelta()
                - delta.cortisolDelta()
                - delta.attachmentGapDelta();
        double maxAbs = Math.max(
                Math.max(Math.abs(delta.dopamineDelta()), Math.abs(delta.cortisolDelta())),
                Math.max(
                        Math.max(Math.abs(delta.oxytocinDelta()), Math.abs(delta.arousalDelta())),
                        Math.max(Math.abs(delta.attachmentGapDelta()), Math.abs(delta.selfWorthDelta()))));
        if (maxAbs < 0.05) {
            return bundles.get(eff, "overall.neutral");
        }
        if (posScore >= 0.45) {
            return bundles.get(eff, "overall.warm");
        }
        if (posScore <= -0.45) {
            return bundles.get(eff, "overall.negative");
        }
        if (delta.cortisolDelta() > 0.12 && delta.oxytocinDelta() > 0.08) {
            return bundles.get(eff, "overall.mixed");
        }
        if (posScore > 0.08) {
            return bundles.get(eff, "overall.mildPositive");
        }
        if (posScore < -0.08) {
            return bundles.get(eff, "overall.mildNegative");
        }
        return bundles.get(eff, "overall.balanced");
    }

    private List<String> renderCoreBodyLines(StateTransitionSnapshot snapshot, EmotionGuidanceLang eff) {
        List<String> lines = new ArrayList<>();
        String sep = bundles.get(eff, "listSeparator");
        String end = bundles.get(eff, "sentenceEnd");

        if (snapshot.hoursSinceLastTurn() >= 12.0) {
            String formattedHours = String.format(Locale.ROOT, "%.1f", snapshot.hoursSinceLastTurn());
            lines.add(bundles.get(eff, "timeContext").replace("{hours}", formattedHours));
        }

        List<String> salient = new ArrayList<>();
        for (HormoneKey key : HormoneKey.values()) {
            double drift = snapshot.drift().getOrDefault(key, 0.0);
            if (Math.abs(drift) < 0.08) {
                continue;
            }
            String driftKey = "drift." + key.code() + (drift > 0.0 ? ".high" : ".low");
            salient.add(bundles.get(eff, driftKey));
        }
        if (!salient.isEmpty()) {
            lines.add(bundles.get(eff, "currentMoodPrefix") + String.join(sep, salient) + end);
        } else {
            lines.add(bundles.get(eff, "currentMoodBaseline"));
        }

        String overallStimulus = summarizeOverallStimulus(snapshot.stimulus(), eff);
        lines.add(bundles.get(eff, "latestReactionPrefix") + overallStimulus);

        RelationalLedgerVector rel = snapshot.relationalAfter();
        String bondKey =
                switch (rel.bondStage()) {
                    case EARLY_ACQUAINTANCE -> "bond.early";
                    case FAMILIAR_CLOSENESS -> "bond.familiar";
                    case DEEP_BOND -> "bond.deep";
                };
        List<String> relBits = new ArrayList<>();
        relBits.add(bundles.get(eff, bondKey));
        if (rel.guardedness() >= 0.45) {
            relBits.add(bundles.get(eff, "rel.guardedness"));
        }
        if (rel.romanticPull() >= 0.35 && rel.guardedness() < 0.50) {
            relBits.add(bundles.get(eff, "rel.romanticPull"));
        }
        lines.add(bundles.get(eff, "relationalPrefix") + String.join(sep, relBits) + end);

        lines.add(bundles.get(eff, "drive." + snapshot.activeDriveCode().name()));
        lines.add(bundles.get(eff, "guard." + snapshot.boundaryGuardLevel().name()));
        return lines;
    }
}
