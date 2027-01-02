package fun.freechat.service.chat.emotion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Data
@Component
public class EmotionProperties {

    @Value("${chat.emotion.enabled:true}")
    private boolean enabled = true;

    @Value("${chat.emotion.allowCustomEndpoints:true}")
    private boolean allowCustomEndpoints = true;

    @Value("${chat.emotion.defaultTimeoutMs:4500}")
    private int defaultTimeoutMs = 4500;

    @Value("${chat.emotion.deadlineMs:5000}")
    private int deadlineMs = 5000;

    @Value("${chat.emotion.maxTimeoutMs:15000}")
    private int maxTimeoutMs = 15000;

    @Value("${chat.emotion.minTimeoutMs:1000}")
    private int minTimeoutMs = 1000;

    @Value("${chat.emotion.maxConcurrentEncodes:32}")
    private int maxConcurrentEncodes = 32;

    @Value("${chat.emotion.maxHistoryContextMessages:4}")
    private int maxHistoryContextMessages = 4;

    @Value("${chat.emotion.maxContextMessageChars:600}")
    private int maxContextMessageChars = 600;

    @Value("${chat.emotion.maxUserInputChars:1500}")
    private int maxUserInputChars = 1500;

    @Value("${chat.emotion.bufferStreamForSafetyGate:false}")
    private boolean bufferStreamForSafetyGate = false;

    @Value("${chat.emotion.historyRetentionDays:30}")
    private int historyRetentionDays = 30;

    @Value("${chat.emotion.historyMaxRowsPerChat:1000}")
    private int historyMaxRowsPerChat = 1000;

    private List<String> allowedHosts = new ArrayList<>();

    @Value("${chat.emotion.allowedHosts:}")
    public void setAllowedHostsCsv(String csv) {
        if (StringUtils.isBlank(csv)) {
            this.allowedHosts = new ArrayList<>();
            return;
        }
        this.allowedHosts = Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
    }
}
