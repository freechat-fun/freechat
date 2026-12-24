package fun.freechat.service.chat.live;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * SSRF & allowlist validator for {@code live_params.baseUrl} (§13 / L10).
 * Applied on both backend save ({@code CharacterApi}) and session connect ({@code LiveCoordinator}).
 */
@Component
public class LiveEndpointValidator {
    private final LiveProperties properties;

    @Autowired
    public LiveEndpointValidator(LiveProperties properties) {
        this.properties = Objects.requireNonNull(properties, "properties is required");
    }

    public void validateBaseUrlOrNull(String baseUrl) {
        if (StringUtils.isBlank(baseUrl)) {
            return;
        }
        URI uri;
        try {
            uri = URI.create(baseUrl.trim());
        } catch (IllegalArgumentException e) {
            throw LiveException.endpointForbidden("Invalid live baseUrl syntax");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !"https".equalsIgnoreCase(scheme)) {
            throw LiveException.endpointForbidden("Live baseUrl must use https");
        }
        if (uri.getUserInfo() != null) {
            throw LiveException.endpointForbidden("Live baseUrl must not contain userinfo");
        }
        String host = uri.getHost();
        if (StringUtils.isBlank(host)) {
            throw LiveException.endpointForbidden("Live baseUrl host is missing");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (isDisallowedHostName(normalizedHost)) {
            throw LiveException.endpointForbidden("Private or loopback live baseUrl host is forbidden");
        }
        if (!matchesAllowedHosts(normalizedHost, properties.getAllowedHosts())) {
            throw LiveException.endpointForbidden("Live baseUrl host is not in chat.live.allowedHosts");
        }
        rejectPrivateIpLiteralOrDns(normalizedHost);
    }

    public void validateProvider(String provider) {
        if (StringUtils.isBlank(provider)) {
            throw LiveException.notConfigured("Live model provider is missing");
        }
        String normalized = provider.trim().toLowerCase(Locale.ROOT);
        boolean allowed = properties.getAllowedProviders().stream()
                .filter(StringUtils::isNotBlank)
                .map(p -> p.trim().toLowerCase(Locale.ROOT))
                .anyMatch(normalized::equals);
        if (!allowed) {
            throw LiveException.endpointForbidden("Live provider is not enabled on this platform: " + normalized);
        }
    }

    private static boolean matchesAllowedHosts(String host, List<String> allowedHosts) {
        if (allowedHosts == null || allowedHosts.isEmpty()) {
            return false;
        }
        for (String rule : allowedHosts) {
            if (StringUtils.isBlank(rule)) {
                continue;
            }
            String pattern = rule.trim().toLowerCase(Locale.ROOT);
            if (pattern.equals(host)) {
                return true;
            }
            if (pattern.startsWith("*.")
                    && host.endsWith(pattern.substring(1))
                    && host.length() > pattern.length() - 1) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDisallowedHostName(String host) {
        return "localhost".equals(host)
                || host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || "metadata.google.internal".equals(host);
    }

    private static void rejectPrivateIpLiteralOrDns(String host) {
        // First check literal IP forms without DNS (works cleanly offline and catches IPv4/IPv6 literals).
        String bareHost = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
        if (looksLikeIpLiteral(bareHost)) {
            try {
                InetAddress addr = InetAddress.getByName(bareHost);
                if (isPrivateOrSpecialAddress(addr)) {
                    throw LiveException.endpointForbidden("Private, loopback, or metadata IP address is forbidden");
                }
            } catch (UnknownHostException e) {
                throw LiveException.endpointForbidden("Unresolvable IP literal in live baseUrl");
            }
            return;
        }
        // Best-effort DNS resolution check when online; if an allowlisted host resolves to a private IP, reject.
        try {
            for (InetAddress addr : InetAddress.getAllByName(bareHost)) {
                if (isPrivateOrSpecialAddress(addr)) {
                    throw LiveException.endpointForbidden("Live baseUrl resolved to a forbidden private IP address");
                }
            }
        } catch (UnknownHostException ignored) {
            // Allowlisted external hostname in offline/test environments without DNS.
        }
    }

    private static boolean looksLikeIpLiteral(String host) {
        if (host.contains(":")) {
            return true;
        }
        boolean allDigitsAndDots = !host.isEmpty();
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            if ((c < '0' || c > '9') && c != '.') {
                allDigitsAndDots = false;
                break;
            }
        }
        return allDigitsAndDots;
    }

    private static boolean isPrivateOrSpecialAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            // 100.64.0.0/10 CGNAT, 169.254.0.0/16 metadata/link-local, 0.0.0.0/8, 127.0.0.0/8
            if (b0 == 0 || b0 == 10 || b0 == 127) {
                return true;
            }
            if (b0 == 100 && b1 >= 64 && b1 <= 127) {
                return true;
            }
            if (b0 == 169 && b1 == 254) {
                return true;
            }
            if (b0 == 172 && b1 >= 16 && b1 <= 31) {
                return true;
            }
            if (b0 == 192 && b1 == 168) {
                return true;
            }
        } else if (bytes.length == 16) {
            int b0 = bytes[0] & 0xFF;
            // fc00::/7 Unique local IPv6
            if ((b0 & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }
}
