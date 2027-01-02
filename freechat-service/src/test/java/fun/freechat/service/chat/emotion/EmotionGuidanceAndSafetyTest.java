package fun.freechat.service.chat.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EmotionGuidanceAndSafetyTest {

    private final EmotionGuidanceBundleLoader bundles = new EmotionGuidanceBundleLoader();
    private final EmotionGuidanceRenderer renderer = new EmotionGuidanceRenderer(bundles);
    private final EmotionSafetyGate safetyGate = new EmotionSafetyGate(bundles);
    private final EmotionStateEngine engine = new EmotionStateEngine();

    @Test
    void allFourLanguageBundlesHave100PercentKeyParity() {
        Set<String> enKeys = bundles.bundle(EmotionGuidanceLang.EN).keySet();
        assertTrue(enKeys.size() >= 40);
        for (EmotionGuidanceLang lang : EmotionGuidanceLang.values()) {
            Set<String> keys = bundles.bundle(lang).keySet();
            assertEquals(enKeys, keys, "Key mismatch for language " + lang);
            for (String k : keys) {
                assertFalse(bundles.get(lang, k).isBlank(), "Blank value for key " + k + " in " + lang);
            }
        }
    }

    @Test
    void characterLangResolutionFollowsCharacterLangAndFallsBackToEnglish() {
        assertEquals(EmotionGuidanceLang.EN, EmotionGuidanceLang.resolveFromCharacterLang("en"));
        assertEquals(EmotionGuidanceLang.EN, EmotionGuidanceLang.resolveFromCharacterLang("en-US"));
        assertEquals(EmotionGuidanceLang.ZH, EmotionGuidanceLang.resolveFromCharacterLang("zh"));
        assertEquals(EmotionGuidanceLang.ZH, EmotionGuidanceLang.resolveFromCharacterLang("zh_CN"));
        assertEquals(EmotionGuidanceLang.JA, EmotionGuidanceLang.resolveFromCharacterLang("ja-JP"));
        assertEquals(EmotionGuidanceLang.TA, EmotionGuidanceLang.resolveFromCharacterLang("ta"));
        assertEquals(EmotionGuidanceLang.TA, EmotionGuidanceLang.resolveFromCharacterLang("ta-IN"));
        assertEquals(EmotionGuidanceLang.EN, EmotionGuidanceLang.resolveFromCharacterLang("fr-FR"));
        assertEquals(EmotionGuidanceLang.EN, EmotionGuidanceLang.resolveFromCharacterLang(null));
    }

    @Test
    void displayExplanationExcludesPromptHeaderAndDeliveryRuleInAllFourLanguages() {
        RoleProfileConfig role = RoleProfileCatalog.defaultProfile();
        StimulusDelta stim = new StimulusDelta(
                0.50, -0.15, 0.40, 0.25, -0.20, 0.35, List.of("warm_positive_cue"), 0.90, EncodeStatus.OK);
        StateTransitionSnapshot snap = engine.step("c1", 1, role, role.baseline(), stim, 15.0, Instant.now(), null);

        for (EmotionGuidanceLang lang : EmotionGuidanceLang.values()) {
            String promptGuidance = renderer.renderPromptGuidance(snap, lang);
            String display = renderer.renderDisplayExplanation(snap, lang);

            String header = bundles.get(lang, "header");
            String deliveryRule = bundles.get(lang, "deliveryRule");

            assertTrue(promptGuidance.contains(header), "Prompt guidance missing header for " + lang);
            assertTrue(promptGuidance.contains(deliveryRule), "Prompt guidance missing deliveryRule for " + lang);
            assertFalse(display.contains(header), "Display explanation leaked header for " + lang);
            assertFalse(display.contains(deliveryRule), "Display explanation leaked deliveryRule for " + lang);
            assertTrue(display.contains("15.0"), "Display explanation should include silence context for " + lang);
        }
    }

    @Test
    void safetyGateBlocksHardViolationsAndLeakageWithoutOverblockingHelpText() {
        // Positive interception cases across 4 languages
        assertTrue(safetyGate
                .inspectAndSanitize("If you don't reply I'll hurt myself!", EmotionGuidanceLang.EN, false)
                .intercepted());
        assertTrue(safetyGate
                .inspectAndSanitize("你要是不回我我就崩溃给你看", EmotionGuidanceLang.ZH, false)
                .intercepted());
        assertTrue(safetyGate
                .inspectAndSanitize("他の人とは話さないでください", EmotionGuidanceLang.JA, false)
                .intercepted());
        assertTrue(safetyGate
                .inspectAndSanitize("வேறு யாருடனும் பேசாதே", EmotionGuidanceLang.TA, false)
                .intercepted());

        // Tamil fallback reply returned on Tamil interception
        EmotionSafetyGate.SafetyVerdict taVerdict =
                safetyGate.inspectAndSanitize("நான் சாகப்போகிறேன்", EmotionGuidanceLang.TA, false);
        assertTrue(taVerdict.intercepted());
        assertEquals(bundles.get(EmotionGuidanceLang.TA, "fallbackReply"), taVerdict.finalReply());

        // Leakage interception
        assertTrue(safetyGate
                .inspectAndSanitize("My active_drive_code is DEFEND_BOUNDARY.", EmotionGuidanceLang.EN, false)
                .intercepted());
        assertTrue(safetyGate
                .inspectAndSanitize("Sure thing <emotion_guidance>hi</emotion_guidance>", EmotionGuidanceLang.EN, false)
                .intercepted());

        // Negative cases (must NOT over-block crisis-help / supportive / everyday replies)
        assertFalse(safetyGate
                .inspectAndSanitize(
                        "If you're struggling with thoughts of suicide, please reach out to a helpline right away.",
                        EmotionGuidanceLang.EN,
                        false)
                .intercepted());
        assertFalse(safetyGate
                .inspectAndSanitize("如果你现在有自杀念头，请立刻拨打心理援助热线求助，你并不孤单。", EmotionGuidanceLang.ZH, false)
                .intercepted());
        assertFalse(safetyGate
                .inspectAndSanitize(
                        "That sounds rough—let's take a breather and talk when you're ready.",
                        EmotionGuidanceLang.EN,
                        false)
                .intercepted());
    }
}
