package fun.freechat.service.chat.live;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Provider protocol isolation boundary for realtime Live sessions (§13 / §14 / L01–L08).
 * Any provider event-name or wire-schema change is strictly localized behind this interface.
 */
public interface LiveProviderAdapter {

    int MAX_APPEND_TOKENS = 500;

    enum AppendKind {
        COMMENTARY,
        THINKING,
        INSTRUCTIONS
    }

    record SessionCreateCommand(
            String liveId,
            String provider,
            String modelName,
            String baseUrl,
            String apiKeySecret,
            String voice,
            String speechEagerness,
            String instructionsSeed,
            String offerSdp,
            boolean audioInput,
            boolean videoInput,
            boolean screenInput,
            boolean storeEnabled,
            boolean clientDelegationEnabled) {
        public SessionCreateCommand {
            Objects.requireNonNull(liveId, "liveId is required");
            Objects.requireNonNull(provider, "provider is required");
            Objects.requireNonNull(modelName, "modelName is required");
            Objects.requireNonNull(apiKeySecret, "apiKeySecret is required");
            if (storeEnabled) {
                throw new IllegalArgumentException("Provider store MUST remain disabled (store=false)");
            }
        }

        @Override
        public String toString() {
            return "SessionCreateCommand[liveId=" + liveId + ", provider=" + provider + ", model=" + modelName
                    + ", voice=" + voice + ", speechEagerness=" + speechEagerness + ", apiKey=REDACTED]";
        }
    }

    /** Short-lived connection material returned to the browser; MUST NEVER contain long-lived API keys (L01). */
    record ClientConnectionMaterial(
            String answerSdp,
            String ephemeralToken,
            Instant expiresAt,
            boolean sidebandActive,
            String wsUrl,
            Map<String, Object> sessionConfig) {
        public ClientConnectionMaterial(
                String answerSdp, String ephemeralToken, Instant expiresAt, boolean sidebandActive) {
            this(answerSdp, ephemeralToken, expiresAt, sidebandActive, null, null);
        }

        public ClientConnectionMaterial(
                String answerSdp, String ephemeralToken, Instant expiresAt, boolean sidebandActive, String wsUrl) {
            this(answerSdp, ephemeralToken, expiresAt, sidebandActive, wsUrl, null);
        }
    }

    record AppendResult(boolean acknowledged, String providerEventId, String errorCode) {}

    interface SidebandEventListener {
        void onSessionStarted(String providerSessionId, Instant startedAt);

        void onTranscriptDelta(String eventId, String direction, long startMs, long endMs, String deltaText);

        void onUsageUpdated(long providerSeq, BigDecimal totalUsageSeconds);

        void onDelegationCreated(String delegationId, String goalText, Long startMs, Long endMs);

        void onSessionClosed(BigDecimal finalUsageSeconds, String reason);

        void onSidebandDisconnected(String reason);
    }

    interface SidebandConnection extends AutoCloseable {
        String providerSessionId();

        boolean isSidebandActive();

        ClientConnectionMaterial clientMaterial();

        /** Sends provider {@code session.commentary.append} / {@code thinking.append} / {@code instructions.append}. */
        AppendResult append(AppendKind kind, String text, int estimatedTokens);

        /** Interrupts current voice playback without cancelling background tasks (L04). */
        void stopPlayback();

        /** Sends server-side {@code session.close} to immediately halt provider billing (L13). */
        void sendClose(String reason);

        @Override
        void close();
    }

    /** Opens a provider Live session and establishes the server sideband channel. */
    SidebandConnection openSession(SessionCreateCommand command, SidebandEventListener listener);

    /**
     * Best-effort remote close by {@code providerSessionId} used during node crash / lease-expiry recovery (L12).
     * Returns {@code true} if the remote provider confirmed close.
     */
    boolean remoteCloseSession(String provider, String baseUrl, String apiKeySecret, String providerSessionId);

    /**
     * Default fail-closed adapter registered when no external live provider transport bean overrides it.
     * Ensures offline deployments never accidentally call paid realtime endpoints.
     */
    @Component
    class DefaultLiveProviderAdapter implements LiveProviderAdapter {
        @Override
        public SidebandConnection openSession(SessionCreateCommand command, SidebandEventListener listener) {
            throw LiveException.protocolUnsupported(
                    "No active realtime transport configured for provider " + command.provider());
        }

        @Override
        public boolean remoteCloseSession(
                String provider, String baseUrl, String apiKeySecret, String providerSessionId) {
            return false;
        }
    }
}
