package fun.freechat.service.chat.emotion;

import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Loads immutable 4-language ({@code en}, {@code zh}, {@code ja}, {@code ta}) emotion guidance
 * resource bundles from classpath {@code /emotion/guidance_{lang}.json}.
 */
@Component
public class EmotionGuidanceBundleLoader {

    private static final TypeReference<Map<String, String>> MAP_TYPE = new TypeReference<>() {};

    private final Map<EmotionGuidanceLang, Map<String, String>> bundles;

    @Autowired
    public EmotionGuidanceBundleLoader() {
        this(new ObjectMapper());
    }

    public EmotionGuidanceBundleLoader(ObjectMapper objectMapper) {
        EnumMap<EmotionGuidanceLang, Map<String, String>> loaded = new EnumMap<>(EmotionGuidanceLang.class);
        for (EmotionGuidanceLang lang : EmotionGuidanceLang.values()) {
            String path = "/emotion/guidance_" + lang.code() + ".json";
            try (InputStream is = EmotionGuidanceBundleLoader.class.getResourceAsStream(path)) {
                if (is == null) {
                    throw new IllegalStateException("Missing emotion guidance bundle resource: " + path);
                }
                Map<String, String> entries = objectMapper.readValue(is, MAP_TYPE);
                loaded.put(lang, Collections.unmodifiableMap(entries));
            } catch (IllegalStateException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Failed to load emotion guidance bundle: " + path, e);
            }
        }
        this.bundles = Collections.unmodifiableMap(loaded);
    }

    public Map<String, String> bundle(EmotionGuidanceLang lang) {
        EmotionGuidanceLang effective = lang != null ? lang : EmotionGuidanceLang.EN;
        return bundles.getOrDefault(effective, bundles.get(EmotionGuidanceLang.EN));
    }

    public String get(EmotionGuidanceLang lang, String key) {
        Map<String, String> map = bundle(lang);
        String val = map.get(key);
        if (val != null) {
            return val;
        }
        return bundles.get(EmotionGuidanceLang.EN).getOrDefault(key, key);
    }
}
