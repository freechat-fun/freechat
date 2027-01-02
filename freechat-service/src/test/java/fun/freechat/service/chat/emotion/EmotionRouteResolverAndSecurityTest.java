package fun.freechat.service.chat.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fun.freechat.langchain4j.model.dashscope.DashScopeDecisionModel;
import fun.freechat.service.ai.AiModelFactory;
import fun.freechat.service.enums.ModelProvider;
import fun.freechat.service.util.InfoUtils;
import java.net.InetAddress;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EmotionRouteResolverAndSecurityTest {

    private EmotionEndpointValidator publicDnsValidator(EmotionProperties props) {
        return new EmotionEndpointValidator(props, host -> new InetAddress[] {InetAddress.getByName("93.184.216.34")});
    }

    @Test
    void p001_dashScopeAndGoogleChatJsonNeverFallBackToOpenAiDefault() {
        EmotionProperties props = new EmotionProperties();
        EmotionEndpointValidator validator = publicDnsValidator(props);

        // DashScope non-decision model with blank baseUrl MUST route to DashScope compatible endpoint, NOT OpenAI
        EmotionRouteResolver.RouteResolution dashFallback = EmotionRouteResolver.resolve(
                ModelProvider.DASH_SCOPE,
                "qwen-turbo",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.DASH_SCOPE,
                null,
                validator);
        assertTrue(dashFallback.supported());
        assertFalse(dashFallback.nativeDecision());
        assertEquals(EmotionRouteResolver.DEFAULT_DASHSCOPE_COMPAT_URL, dashFallback.effectiveBaseUrl());
        assertTrue(dashFallback.canInheritMainKey());

        // Google AI explicit openai_chat_json with blank baseUrl MUST route to Google AI OpenAI-compat endpoint
        EmotionRouteResolver.RouteResolution geminiFallback = EmotionRouteResolver.resolve(
                ModelProvider.GOOGLE_AI,
                "gemini-2.5-flash",
                EmotionParams.PROTOCOL_OPENAI_CHAT_JSON,
                null,
                ModelProvider.GOOGLE_AI,
                null,
                validator);
        assertTrue(geminiFallback.supported());
        assertFalse(geminiFallback.nativeDecision());
        assertEquals(EmotionRouteResolver.DEFAULT_GOOGLE_AI_OPENAI_COMPAT_URL, geminiFallback.effectiveBaseUrl());
        assertTrue(geminiFallback.canInheritMainKey());

        // Unknown / unsupported provider without compatible endpoint is rejected with zero outbound traffic
        EmotionRouteResolver.RouteResolution unsupported = EmotionRouteResolver.resolve(
                ModelProvider.OLLAMA,
                "llama3",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.OLLAMA,
                null,
                validator);
        assertFalse(unsupported.supported());

        // AiModelFactory refuses blank baseUrl on emotion OpenAI-compatible chat model
        assertThrows(
                IllegalArgumentException.class,
                () -> AiModelFactory.createEmotionOpenAiChatModel(
                        "sk-test", "qwen-turbo", Map.of(), Duration.ofSeconds(3)));
    }

    @Test
    void p001_mainPromptTaskCustomGatewayBlocksDefaultKeyInheritance() {
        EmotionProperties props = new EmotionProperties();
        EmotionEndpointValidator validator = publicDnsValidator(props);

        EmotionRouteResolver.RouteResolution gatewayMismatch = EmotionRouteResolver.resolve(
                ModelProvider.OPEN_AI,
                "gpt-6-luna",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.OPEN_AI,
                "https://custom-gateway.example.com/v1",
                validator);
        assertTrue(gatewayMismatch.supported());
        assertFalse(gatewayMismatch.canInheritMainKey());

        // Google AI native decision MUST include /v1beta so GeminiService resolves /v1beta/decisions
        EmotionRouteResolver.RouteResolution geminiNative = EmotionRouteResolver.resolve(
                ModelProvider.GOOGLE_AI,
                "gemini-decision",
                EmotionParams.PROTOCOL_NATIVE_DECISION,
                null,
                ModelProvider.GOOGLE_AI,
                null,
                validator);
        assertTrue(geminiNative.supported());
        assertTrue(geminiNative.nativeDecision());
        assertEquals("https://generativelanguage.googleapis.com/v1beta", geminiNative.effectiveBaseUrl());

        // Same host/origin but DIFFERENT workspace path MUST NOT inherit main key!
        EmotionRouteResolver.RouteResolution differentWorkspacePath = EmotionRouteResolver.resolve(
                ModelProvider.DASH_SCOPE,
                "decision-model",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.DASH_SCOPE,
                "https://dashscope.aliyuncs.com/workspace-a/compatible-mode/v1",
                validator);
        assertTrue(differentWorkspacePath.supported());
        assertFalse(differentWorkspacePath.canInheritMainKey());

        // Percent-encoded or non-canonical path MUST NOT inherit main key (strict whitelist only!)
        EmotionRouteResolver.RouteResolution encodedPath = EmotionRouteResolver.resolve(
                ModelProvider.OPEN_AI,
                "gpt-6-luna",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.OPEN_AI,
                "https://api.openai.com/%761",
                validator);
        assertTrue(encodedPath.supported());
        assertFalse(encodedPath.canInheritMainKey());

        // Same canonical official endpoint allows inheritance
        EmotionRouteResolver.RouteResolution sameOrigin = EmotionRouteResolver.resolve(
                ModelProvider.OPEN_AI,
                "gpt-6-luna",
                EmotionParams.PROTOCOL_AUTO,
                null,
                ModelProvider.OPEN_AI,
                "https://api.openai.com/v1",
                validator);
        assertTrue(sameOrigin.supported());
        assertTrue(sameOrigin.canInheritMainKey());
    }

    @Test
    void p101_p102_endpointValidatorAndDashScopeRejectQueryFragmentAndDisabledCustom() {
        EmotionProperties props = new EmotionProperties();
        EmotionEndpointValidator validator = publicDnsValidator(props);

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateCustomBaseUrl("https://api.example.com/v1?key=secret"));
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateCustomBaseUrl("https://api.example.com/v1#frag"));

        assertThrows(
                IllegalArgumentException.class,
                () -> DashScopeDecisionModel.builder()
                        .apiKey("sk-test")
                        .baseUrl("https://ws-1.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1?x=1")
                        .build());

        // Disabling custom endpoints blocks any custom baseUrl
        props.setAllowCustomEndpoints(false);
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateCustomBaseUrl("https://ws-1.ap-southeast-1.maas.aliyuncs.com"));
    }

    @Test
    void p201_emotionParamsParseStrictRejectsMalformedTypesAndUnknownProtocol() {
        assertThrows(
                IllegalArgumentException.class,
                () -> EmotionParams.parseStrict("{\"protocol\":\"bogus\"}", InfoUtils.defaultMapper()));
        assertThrows(
                IllegalArgumentException.class,
                () -> EmotionParams.parseStrict("{\"roleProfileId\":\"missing\"}", InfoUtils.defaultMapper()));
        assertThrows(
                IllegalArgumentException.class,
                () -> EmotionParams.parseStrict("{\"baseUrl\":123}", InfoUtils.defaultMapper()));

        // Legacy timeoutMs in persisted JSON is ignored because timeout is server-controlled (3s default).
        EmotionParams ok = EmotionParams.parseStrict(
                "{\"roleProfileId\":\"slow_burn\",\"protocol\":\"native_decision\",\"timeoutMs\":9000}",
                InfoUtils.defaultMapper());
        assertEquals("slow_burn", ok.roleProfileId());
        assertEquals(EmotionParams.PROTOCOL_NATIVE_DECISION, ok.protocol());
        assertNull(ok.timeoutMs());
        assertFalse(ok.toSafeExportMap().containsKey("timeoutMs"));

        // Server default timeout & deadline are unified to 3000ms.
        EmotionProperties defaults = new EmotionProperties();
        assertEquals(3000, defaults.getDefaultTimeoutMs());
        assertEquals(3000, defaults.getDeadlineMs());

        // Exactly 4 distinct built-in personality presets, plus legacy alias compatibility.
        assertEquals(4, RoleProfileCatalog.all().size());
        for (String id : List.of(
                RoleProfileCatalog.UPBEAT_EXTROVERT_ID,
                RoleProfileCatalog.SLOW_BURN_ID,
                RoleProfileCatalog.CALM_RESTRAINED_ID,
                RoleProfileCatalog.SENSITIVE_GUARDED_ID)) {
            assertTrue(RoleProfileCatalog.isSupported(id), "Preset should be supported: " + id);
            assertEquals(id, RoleProfileCatalog.resolve(id).roleId());
        }
        assertEquals(RoleProfileCatalog.SENSITIVE_GUARDED_ID, RoleProfileCatalog.canonicalId("direct_sensitive"));
    }
}
