package fun.freechat.service.chat.live;

import fun.freechat.model.CharacterBackend;
import fun.freechat.model.ChatContext;
import fun.freechat.model.PromptTask;
import fun.freechat.service.ai.AiApiKeyService;
import fun.freechat.service.ai.AiModelInfo;
import fun.freechat.service.ai.CloseableAiApiKey;
import fun.freechat.service.util.InfoUtils;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 4-tier Live credential resolution with strict same-provider isolation (§13 / L11):
 * <ol>
 *   <li>Chatter dedicated Live BYOK ({@code chat_context.live_api_key_*}) -> {@link LiveBillingMode#CHATTER_BYOK}</li>
 *   <li>Chatter main chat BYOK ({@code chat_context.api_key_*}) ONLY IF {@code liveProvider == chatProvider} -> {@link LiveBillingMode#CHATTER_BYOK}</li>
 *   <li>Creator dedicated Live key ({@code character_backend.live_api_key_*}) -> {@link LiveBillingMode#CREATOR_QUOTA}</li>
 *   <li>Creator main chat key ({@code prompt_task.api_key_*}) ONLY IF {@code liveProvider == chatProvider} -> {@link LiveBillingMode#CREATOR_QUOTA}</li>
 * </ol>
 * Cross-provider key inheritance is strictly forbidden.
 */
@Service
public class LiveCredentialResolver {

    public enum CredentialTier {
        CHATTER_DEDICATED_LIVE,
        CHATTER_INHERITED_CHAT,
        CREATOR_DEDICATED_LIVE,
        CREATOR_INHERITED_CHAT
    }

    public static final class ResolvedLiveCredential implements AutoCloseable {
        private final LiveBillingMode billingMode;
        private final CredentialTier tier;
        private final String provider;
        private final CloseableAiApiKey key;

        public ResolvedLiveCredential(
                LiveBillingMode billingMode, CredentialTier tier, String provider, CloseableAiApiKey key) {
            this.billingMode = Objects.requireNonNull(billingMode, "billingMode is required");
            this.tier = Objects.requireNonNull(tier, "tier is required");
            this.provider = Objects.requireNonNull(provider, "provider is required");
            this.key = Objects.requireNonNull(key, "key is required");
        }

        public LiveBillingMode billingMode() {
            return billingMode;
        }

        public CredentialTier tier() {
            return tier;
        }

        public String provider() {
            return provider;
        }

        public String secretToken() {
            return key.token();
        }

        @Override
        public void close() {
            closeQuietly(key);
        }

        @Override
        public String toString() {
            return "ResolvedLiveCredential[billingMode=" + billingMode + ", tier=" + tier + ", provider=" + provider
                    + ", secret=REDACTED]";
        }
    }

    private final AiApiKeyService aiApiKeyService;

    @Autowired
    public LiveCredentialResolver(AiApiKeyService aiApiKeyService) {
        this.aiApiKeyService = Objects.requireNonNull(aiApiKeyService, "aiApiKeyService is required");
    }

    public ResolvedLiveCredential resolve(
            ChatContext chatContext, CharacterBackend backend, PromptTask chatPromptTask, String characterOwnerUserId) {
        Objects.requireNonNull(chatContext, "chatContext is required");
        Objects.requireNonNull(backend, "backend is required");

        AiModelInfo liveModel = InfoUtils.toAiModelInfo(backend.getLiveModelId());
        if (liveModel == null
                || StringUtils.isBlank(liveModel.getProvider())
                || "unknown".equalsIgnoreCase(liveModel.getProvider())) {
            throw LiveException.notConfigured("Character backend does not configure a valid liveModelId");
        }
        String liveProvider = liveModel.getProvider();

        String chatProvider = null;
        if (chatPromptTask != null && StringUtils.isNotBlank(chatPromptTask.getModelId())) {
            AiModelInfo chatModel = InfoUtils.toAiModelInfo(chatPromptTask.getModelId());
            if (chatModel != null && !"unknown".equalsIgnoreCase(chatModel.getProvider())) {
                chatProvider = chatModel.getProvider();
            }
        }
        boolean sameProvider = chatProvider != null && liveProvider.equalsIgnoreCase(chatProvider);

        // Tier 1: Chatter dedicated Live BYOK (works across different providers!)
        CloseableAiApiKey tier1 =
                resolveKey(chatContext.getUserId(), chatContext.getLiveApiKeyName(), chatContext.getLiveApiKeyValue());
        if (tier1 != null) {
            return new ResolvedLiveCredential(
                    LiveBillingMode.CHATTER_BYOK, CredentialTier.CHATTER_DEDICATED_LIVE, liveProvider, tier1);
        }

        // Tier 2: Chatter main chat BYOK — ONLY when liveProvider == chatProvider
        if (sameProvider) {
            CloseableAiApiKey tier2 =
                    resolveKey(chatContext.getUserId(), chatContext.getApiKeyName(), chatContext.getApiKeyValue());
            if (tier2 != null) {
                return new ResolvedLiveCredential(
                        LiveBillingMode.CHATTER_BYOK, CredentialTier.CHATTER_INHERITED_CHAT, liveProvider, tier2);
            }
        }

        // Tier 3: Creator dedicated Live key
        CloseableAiApiKey tier3 =
                resolveKey(characterOwnerUserId, backend.getLiveApiKeyName(), backend.getLiveApiKeyValue());
        if (tier3 != null) {
            return new ResolvedLiveCredential(
                    LiveBillingMode.CREATOR_QUOTA, CredentialTier.CREATOR_DEDICATED_LIVE, liveProvider, tier3);
        }

        // Tier 4: Creator main chat key — ONLY when liveProvider == chatProvider
        if (sameProvider && chatPromptTask != null) {
            CloseableAiApiKey tier4 =
                    resolveKey(characterOwnerUserId, chatPromptTask.getApiKeyName(), chatPromptTask.getApiKeyValue());
            if (tier4 != null) {
                return new ResolvedLiveCredential(
                        LiveBillingMode.CREATOR_QUOTA, CredentialTier.CREATOR_INHERITED_CHAT, liveProvider, tier4);
            }
        }

        throw LiveException.notConfigured("No valid Live API credential configured for provider " + liveProvider
                + (sameProvider ? "" : " (cross-provider main chat key is not inherited)"));
    }

    private CloseableAiApiKey resolveKey(String ownerUserId, String keyName, String keyValue) {
        if (StringUtils.isNotBlank(keyName) && StringUtils.isNotBlank(ownerUserId)) {
            CloseableAiApiKey byName = aiApiKeyService.use(ownerUserId, keyName);
            if (byName != null && StringUtils.isNotBlank(byName.token())) {
                return byName;
            }
            if (byName != null) {
                closeQuietly(byName);
            }
        }
        if (StringUtils.isNotBlank(keyValue)) {
            CloseableAiApiKey byVal = aiApiKeyService.use(keyValue);
            if (byVal != null && StringUtils.isNotBlank(byVal.token())) {
                return byVal;
            }
            if (byVal != null) {
                closeQuietly(byVal);
            }
        }
        return null;
    }

    private static void closeQuietly(CloseableAiApiKey key) {
        if (key == null) {
            return;
        }
        try {
            key.close();
        } catch (java.io.IOException ignored) {
            // Best-effort cleanup
        }
    }
}
