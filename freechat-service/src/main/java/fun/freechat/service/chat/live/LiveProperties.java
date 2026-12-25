package fun.freechat.service.chat.live;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties bound under {@code chat.live} (declared as a {@code @ConfigurationProperties} bean in
 * {@code HarnessRuntimeConfig}).
 */
public class LiveProperties {
    private List<String> allowedProviders = new ArrayList<>(List.of("open_ai", "google_ai", "dash_scope"));
    private List<String> allowedHosts = new ArrayList<>(List.of(
            "api.openai.com",
            "generativelanguage.googleapis.com",
            "dashscope.aliyuncs.com",
            "dashscope-intl.aliyuncs.com",
            "*.maas.aliyuncs.com"));
    private Duration maxDuration = Duration.ofMinutes(15);
    private Duration creatorTrialMaxDuration = Duration.ofMinutes(5);
    private Duration closeTimeout = Duration.ofSeconds(30);
    private Duration closeBuffer = Duration.ofSeconds(2);
    private Duration quotaWarningBefore = Duration.ofSeconds(30);
    private Duration lease = Duration.ofSeconds(60);
    private Duration transcriptFlushInterval = Duration.ofSeconds(5);
    private int maxConcurrentPerUser = 1;
    private double videoQuotaMultiplier = 1.0d;
    private boolean storeRawMedia = false;

    public List<String> getAllowedProviders() {
        return allowedProviders;
    }

    public void setAllowedProviders(List<String> allowedProviders) {
        this.allowedProviders = allowedProviders == null ? new ArrayList<>() : new ArrayList<>(allowedProviders);
    }

    public List<String> getAllowedHosts() {
        return allowedHosts;
    }

    public void setAllowedHosts(List<String> allowedHosts) {
        this.allowedHosts = allowedHosts == null ? new ArrayList<>() : new ArrayList<>(allowedHosts);
    }

    public Duration getMaxDuration() {
        return maxDuration;
    }

    public void setMaxDuration(Duration maxDuration) {
        this.maxDuration = maxDuration;
    }

    public Duration getCreatorTrialMaxDuration() {
        return creatorTrialMaxDuration;
    }

    public void setCreatorTrialMaxDuration(Duration creatorTrialMaxDuration) {
        this.creatorTrialMaxDuration = creatorTrialMaxDuration;
    }

    public Duration getCloseTimeout() {
        return closeTimeout;
    }

    public void setCloseTimeout(Duration closeTimeout) {
        this.closeTimeout = closeTimeout;
    }

    public Duration getCloseBuffer() {
        return closeBuffer;
    }

    public void setCloseBuffer(Duration closeBuffer) {
        this.closeBuffer = closeBuffer;
    }

    public Duration getQuotaWarningBefore() {
        return quotaWarningBefore;
    }

    public void setQuotaWarningBefore(Duration quotaWarningBefore) {
        this.quotaWarningBefore = quotaWarningBefore;
    }

    public Duration getLease() {
        return lease;
    }

    public void setLease(Duration lease) {
        this.lease = lease;
    }

    public Duration getTranscriptFlushInterval() {
        return transcriptFlushInterval;
    }

    public void setTranscriptFlushInterval(Duration transcriptFlushInterval) {
        this.transcriptFlushInterval = transcriptFlushInterval;
    }

    public int getMaxConcurrentPerUser() {
        return maxConcurrentPerUser;
    }

    public void setMaxConcurrentPerUser(int maxConcurrentPerUser) {
        this.maxConcurrentPerUser = maxConcurrentPerUser;
    }

    public double getVideoQuotaMultiplier() {
        return videoQuotaMultiplier;
    }

    public void setVideoQuotaMultiplier(double videoQuotaMultiplier) {
        this.videoQuotaMultiplier = videoQuotaMultiplier;
    }

    public boolean isStoreRawMedia() {
        return storeRawMedia;
    }

    public void setStoreRawMedia(boolean storeRawMedia) {
        this.storeRawMedia = storeRawMedia;
    }
}
