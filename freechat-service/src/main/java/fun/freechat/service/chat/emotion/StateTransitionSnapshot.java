package fun.freechat.service.chat.emotion;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public record StateTransitionSnapshot(
        String chatId,
        int turnIndex,
        Instant timestampUtc,
        double hoursSinceLastTurn,
        String roleId,
        EmotionVector stateBefore,
        EmotionVector stateAfterDecay,
        StimulusDelta stimulus,
        EmotionVector stateFastAfter,
        EmotionVector stateAfter,
        Map<HormoneKey, Double> drift,
        double tensionEnergy,
        HormoneKey primaryImbalanceKey,
        DriveCode activeDriveCode,
        BoundaryGuardLevel boundaryGuardLevel,
        RelationalLedgerVector relationalBefore,
        RelationalLedgerVector relationalAfter,
        Map<String, Double> relationalDelta,
        double relationalOxytocinBoost) {

    public StateTransitionSnapshot {
        drift = Collections.unmodifiableMap(new EnumMap<>(drift));
        relationalDelta = Collections.unmodifiableMap(new LinkedHashMap<>(relationalDelta));
    }

    public Map<String, Double> driftSnakeCaseMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (HormoneKey key : HormoneKey.values()) {
            map.put(key.code(), drift.getOrDefault(key, 0.0));
        }
        return map;
    }
}
