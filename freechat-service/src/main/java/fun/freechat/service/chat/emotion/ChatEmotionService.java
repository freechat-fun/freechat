package fun.freechat.service.chat.emotion;

import fun.freechat.model.ChatEmotionState;
import java.util.List;

public interface ChatEmotionService {

    ChatEmotionState getState(String chatId);

    boolean commitTurn(
            String chatId,
            String backendId,
            EmotionTurnContext turnContext,
            EmotionVector postReplyState,
            double catharsisRelief,
            Long chatHistoryId,
            String requestId);

    void onHistoryRollback(String chatId, List<Long> deletedHistoryIds, Long remainingMaxHistoryId);

    void resetChat(String chatId);

    default void resetChat(String chatId, String backendId, String roleProfileId) {
        resetChat(chatId);
    }

    void deleteChat(String chatId);

    int cleanupExpiredHistory();
}
