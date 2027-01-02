package fun.freechat.service.chat.emotion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.InetAddress;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmotionEndpointValidatorTest {

    @Test
    void rejectsHttpUserinfoAndPrivateAddresses() {
        EmotionProperties props = new EmotionProperties();
        EmotionEndpointValidator validator = new EmotionEndpointValidator(props, host -> switch (host) {
            case "public.example.com" -> new InetAddress[] {InetAddress.getByName("93.184.216.34")};
            case "loopback.test" -> new InetAddress[] {InetAddress.getByName("127.0.0.1")};
            case "private.test" -> new InetAddress[] {InetAddress.getByName("10.0.0.5")};
            case "meta-aws.test" -> new InetAddress[] {InetAddress.getByName("169.254.169.254")};
            case "meta-ali.test" -> new InetAddress[] {InetAddress.getByName("100.100.100.200")};
            case "ipv6-ula.test" -> new InetAddress[] {InetAddress.getByName("fd00::1")};
            default -> new InetAddress[] {InetAddress.getByName("8.8.8.8")};
        });

        assertDoesNotThrow(() -> validator.validateCustomBaseUrl(""));
        assertDoesNotThrow(() -> validator.validateCustomBaseUrl("https://public.example.com/v1"));
        assertThrows(
                IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("http://public.example.com/v1"));
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateCustomBaseUrl("https://user:pass@public.example.com/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://localhost/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://loopback.test/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://private.test/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://meta-aws.test/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://meta-ali.test/v1"));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://ipv6-ula.test/v1"));
    }

    @Test
    void enforcesAllowedHostsWhenConfigured() {
        EmotionProperties props = new EmotionProperties();
        props.setAllowedHosts(List.of("*.maas.aliyuncs.com", "api.openai.com"));
        EmotionEndpointValidator validator =
                new EmotionEndpointValidator(props, host -> new InetAddress[] {InetAddress.getByName("93.184.216.34")});

        assertDoesNotThrow(() ->
                validator.validateCustomBaseUrl("https://ws-123.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1"));
        assertDoesNotThrow(() -> validator.validateCustomBaseUrl("https://api.openai.com/v1"));
        assertThrows(
                IllegalArgumentException.class, () -> validator.validateCustomBaseUrl("https://evil.example.com/v1"));
    }

    @Test
    void stripsUrlUserInfoForExportSanitization() {
        assertEquals(
                "https://api.example.com/v1",
                EmotionEndpointValidator.stripUrlUserInfo("https://user:secret@api.example.com/v1"));
        assertEquals(
                "https://api.example.com/v1", EmotionEndpointValidator.stripUrlUserInfo("https://api.example.com/v1"));
    }
}
