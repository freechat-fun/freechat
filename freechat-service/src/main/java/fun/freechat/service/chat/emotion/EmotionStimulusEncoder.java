package fun.freechat.service.chat.emotion;

import java.util.List;

public interface EmotionStimulusEncoder {

    record RecentTurn(String role, String content) {}

    StimulusDelta encode(
            String latestUserText,
            EmotionGuidanceLang guidanceLang,
            double hoursSinceLastTurn,
            List<RecentTurn> recentHistory);

    String modelName();
}
