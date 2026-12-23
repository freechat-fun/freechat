package fun.freechat.service.chat.harness;

import java.util.Objects;

public final class QuotaSubject {
    private QuotaSubject() {}

    public static String forChat(String chatId) {
        return "chat:" + requireId(chatId, "chatId");
    }

    public static String forLiveUser(String userId) {
        return "live-user:" + requireId(userId, "userId");
    }

    public static String forLiveChat(String chatId) {
        return "live-chat:" + requireId(chatId, "chatId");
    }

    private static String requireId(String value, String name) {
        String id = Objects.requireNonNull(value, name + " is required").trim();
        if (id.isEmpty() || id.length() > 96) {
            throw new IllegalArgumentException("Invalid " + name);
        }
        return id;
    }
}
