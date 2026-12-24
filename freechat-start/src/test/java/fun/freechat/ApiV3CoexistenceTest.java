package fun.freechat;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.SimpleBeanDefinitionRegistry;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class ApiV3CoexistenceTest {

    @Test
    void v2AndV3ControllersAndAdvicesCoexistWithoutBeanNameCollisions() throws ClassNotFoundException {
        SimpleBeanDefinitionRegistry registry = new SimpleBeanDefinitionRegistry();
        ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(registry);
        scanner.scan("fun.freechat.api");

        Map<String, Class<?>> v2Classes = new HashMap<>();
        Map<String, Class<?>> v3Classes = new HashMap<>();

        for (String beanName : registry.getBeanDefinitionNames()) {
            String className = registry.getBeanDefinition(beanName).getBeanClassName();
            if (className == null) {
                continue;
            }
            Class<?> type = Class.forName(className);
            boolean isApiBean = type.isAnnotationPresent(RestController.class)
                    || type.isAnnotationPresent(RestControllerAdvice.class);
            if (!isApiBean) {
                continue;
            }
            if (className.startsWith("fun.freechat.api.v3.")) {
                String simpleName = type.getSimpleName();
                String expectedBeanName = Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1) + "V3";
                assertEquals(expectedBeanName, beanName, () -> className + " must use *V3 bean naming");
                v3Classes.put(className.substring("fun.freechat.api.v3.".length()), type);
            } else {
                v2Classes.put(className.substring("fun.freechat.api.".length()), type);
            }
        }

        assertEquals(26, v2Classes.size(), "Expected all 26 legacy v2 API classes registered");
        assertFalse(v2Classes.containsKey("TtsApi"), "Legacy v2 TtsApi must be removed");
        assertFalse(v3Classes.containsKey("TtsApi"), "v3 TtsApi must be removed");
        assertTrue(
                v3Classes.keySet().containsAll(v2Classes.keySet()),
                "v3 API classes must cover all legacy v2 API classes plus new v3-only controllers");
        assertTrue(v3Classes.containsKey("ChatRunApi"), "Expected new v3 ChatRunApi registered");
        assertTrue(v3Classes.containsKey("ChatTaskApi"), "Expected new v3 ChatTaskApi registered");
        assertTrue(v3Classes.containsKey("LiveChatApi"), "Expected new v3 LiveChatApi registered");

        for (var entry : v2Classes.entrySet()) {
            Class<?> v2Type = entry.getValue();
            Deprecated deprecated = v2Type.getAnnotation(Deprecated.class);
            assertNotNull(deprecated, () -> v2Type.getName() + " must be @Deprecated");
            assertEquals("3.0.0", deprecated.since());
            assertTrue(deprecated.forRemoval(), () -> v2Type.getName() + " must have forRemoval = true");

            RequestMapping mapping = v2Type.getAnnotation(RequestMapping.class);
            if (mapping != null) {
                for (String path : mapping.value()) {
                    assertTrue(
                            path.startsWith("/api/v2"),
                            () -> v2Type.getName() + " mapping should remain /api/v2*: " + path);
                }
            }
        }

        for (var entry : v3Classes.entrySet()) {
            Class<?> v3Type = entry.getValue();
            assertFalse(
                    v3Type.isAnnotationPresent(Deprecated.class), () -> v3Type.getName() + " must not be @Deprecated");

            RequestMapping mapping = v3Type.getAnnotation(RequestMapping.class);
            if (mapping != null) {
                for (String path : mapping.value()) {
                    assertTrue(
                            path.startsWith("/api/v3"), () -> v3Type.getName() + " mapping must use /api/v3*: " + path);
                }
            }

            RestControllerAdvice advice = v3Type.getAnnotation(RestControllerAdvice.class);
            if (advice != null) {
                assertTrue(advice.assignableTypes().length > 0);
                for (Class<?> target : advice.assignableTypes()) {
                    assertTrue(
                            target.getName().startsWith("fun.freechat.api.v3."),
                            () -> v3Type.getName() + " must target v3 controller, not " + target.getName());
                }
            }
        }
    }
}
