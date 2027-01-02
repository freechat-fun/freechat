package fun.freechat.service.chat.emotion;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Unified SSRF and endpoint safety validator for custom emotion decision-model URLs.
 *
 * <p>Used at backend configuration save, character import, runtime build, and pre-connect hooks.
 */
@Component
public class EmotionEndpointValidator {

    private final EmotionProperties properties;
    private final DnsResolver dnsResolver;

    @FunctionalInterface
    public interface DnsResolver {
        InetAddress[] resolveAll(String host) throws UnknownHostException;
    }

    @Autowired
    public EmotionEndpointValidator(EmotionProperties properties) {
        this(properties, InetAddress::getAllByName);
    }

    public EmotionEndpointValidator(EmotionProperties properties, DnsResolver dnsResolver) {
        this.properties = properties;
        this.dnsResolver = dnsResolver;
    }

    /**
     * Validate a user-supplied custom {@code baseUrl} (blank values are valid and denote the
     * provider's official default endpoint).
     */
    public void validateCustomBaseUrl(String rawBaseUrl) {
        if (StringUtils.isBlank(rawBaseUrl)) {
            return;
        }
        if (properties != null && !properties.isAllowCustomEndpoints()) {
            throw new IllegalArgumentException("Custom emotion endpoints are disabled by server configuration");
        }
        String trimmed = rawBaseUrl.trim();
        if (!trimmed.contains("://")) {
            trimmed = "https://" + trimmed;
        }
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid emotion endpoint URL: " + e.getMessage(), e);
        }
        validateUri(uri);
    }

    public void validateUri(URI uri) {
        if (uri == null) {
            throw new IllegalArgumentException("Emotion endpoint URI must not be null");
        }
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Emotion endpoint must use HTTPS");
        }
        if (StringUtils.isNotEmpty(uri.getRawUserInfo())) {
            throw new IllegalArgumentException("Emotion endpoint URL must not contain credentials");
        }
        if (uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Emotion endpoint URL must not contain query parameters or fragments");
        }
        String host = uri.getHost();
        if (StringUtils.isBlank(host)) {
            throw new IllegalArgumentException("Emotion endpoint URL must contain a valid host");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (normalizedHost.equals("localhost")
                || normalizedHost.endsWith(".localhost")
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")) {
            throw new IllegalArgumentException("Emotion endpoint host is not allowed: " + host);
        }

        List<String> allowedHosts = properties != null ? properties.getAllowedHosts() : List.of();
        if (allowedHosts != null && !allowedHosts.isEmpty() && !matchesAllowedHost(normalizedHost, allowedHosts)) {
            throw new IllegalArgumentException("Emotion endpoint host is not in allowedHosts: " + host);
        }

        InetAddress[] resolved;
        try {
            resolved = dnsResolver.resolveAll(host);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Unable to resolve emotion endpoint host: " + host, e);
        }
        if (resolved == null || resolved.length == 0) {
            throw new IllegalArgumentException("No IP addresses resolved for emotion endpoint host: " + host);
        }
        for (InetAddress address : resolved) {
            if (isForbiddenAddress(address)) {
                throw new IllegalArgumentException("Emotion endpoint resolves to a non-public address");
            }
        }
    }

    /**
     * Validate a live outbound request URI before dispatch. Permits provider-default query params
     * (e.g. Gemini API paths) only when called on the actual HTTP client, while still blocking
     * non-HTTPS, userinfo, private/loopback/metadata IPs, and disallowed hosts.
     */
    public void validateOutboundUri(URI uri) {
        if (uri == null) {
            throw new IllegalArgumentException("Emotion endpoint URI must not be null");
        }
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Emotion endpoint must use HTTPS");
        }
        if (StringUtils.isNotEmpty(uri.getRawUserInfo())) {
            throw new IllegalArgumentException("Emotion endpoint URL must not contain credentials");
        }
        if (uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Emotion endpoint URL must not contain fragments");
        }
        String host = uri.getHost();
        if (StringUtils.isBlank(host)) {
            throw new IllegalArgumentException("Emotion endpoint URL must contain a valid host");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (normalizedHost.equals("localhost")
                || normalizedHost.endsWith(".localhost")
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")) {
            throw new IllegalArgumentException("Emotion endpoint host is not allowed: " + host);
        }
        List<String> allowedHosts = properties != null ? properties.getAllowedHosts() : List.of();
        if (allowedHosts != null && !allowedHosts.isEmpty() && !matchesAllowedHost(normalizedHost, allowedHosts)) {
            throw new IllegalArgumentException("Emotion endpoint host is not in allowedHosts: " + host);
        }
        InetAddress[] resolved;
        try {
            resolved = dnsResolver.resolveAll(host);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Unable to resolve emotion endpoint host: " + host, e);
        }
        if (resolved == null || resolved.length == 0) {
            throw new IllegalArgumentException("No IP addresses resolved for emotion endpoint host: " + host);
        }
        for (InetAddress address : resolved) {
            if (isForbiddenAddress(address)) {
                throw new IllegalArgumentException("Emotion endpoint resolves to a non-public address");
            }
        }
    }

    public static String stripUrlUserInfo(String rawUrl) {
        return sanitizeUrlForExport(rawUrl);
    }

    public static String sanitizeUrlForExport(String rawUrl) {
        if (StringUtils.isBlank(rawUrl)) {
            return null;
        }
        String trimmed = rawUrl.trim();
        try {
            String candidate = trimmed.contains("://") ? trimmed : "https://" + trimmed;
            URI uri = URI.create(candidate);
            if (StringUtils.isBlank(uri.getHost())) {
                return null;
            }
            URI sanitized = new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), uri.getPath(), null, null);
            return sanitized.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static String extractOrigin(String rawUrl) {
        if (StringUtils.isBlank(rawUrl)) {
            return null;
        }
        try {
            String trimmed = rawUrl.trim();
            String candidate = trimmed.contains("://") ? trimmed : "https://" + trimmed;
            URI uri = URI.create(candidate);
            if (StringUtils.isBlank(uri.getScheme()) || StringUtils.isBlank(uri.getHost())) {
                return null;
            }
            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            boolean defaultPort =
                    (port == -1) || ("https".equals(scheme) && port == 443) || ("http".equals(scheme) && port == 80);
            return defaultPort ? scheme + "://" + host : scheme + "://" + host + ":" + port;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean matchesAllowedHost(String host, List<String> allowedHosts) {
        for (String pattern : allowedHosts) {
            if (StringUtils.isBlank(pattern)) {
                continue;
            }
            String p = pattern.trim().toLowerCase(Locale.ROOT);
            if (p.startsWith("*.")) {
                String suffix = p.substring(1); // ".example.com"
                if (host.endsWith(suffix) && host.length() > suffix.length()) {
                    return true;
                }
            } else if (host.equals(p)) {
                return true;
            }
        }
        return false;
    }

    static boolean isForbiddenAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address && bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            // 0.0.0.0/8
            if (b0 == 0) {
                return true;
            }
            // 100.64.0.0/10 (Carrier-grade NAT / Alibaba Cloud internal metadata 100.100.100.200)
            if (b0 == 100 && (b1 >= 64 && b1 <= 127)) {
                return true;
            }
            // 169.254.0.0/16 (AWS/GCP/Azure link-local metadata)
            if (b0 == 169 && b1 == 254) {
                return true;
            }
            // 192.0.0.0/24, 198.18.0.0/15, 240.0.0.0/4
            if ((b0 == 192 && b1 == 0 && (bytes[2] & 0xFF) == 0)
                    || (b0 == 198 && (b1 == 18 || b1 == 19))
                    || b0 >= 240) {
                return true;
            }
        } else if (address instanceof Inet6Address && bytes.length == 16) {
            int b0 = bytes[0] & 0xFF;
            // Unique local fc00::/7 (fc00..fdff)
            if ((b0 & 0xFE) == 0xFC) {
                return true;
            }
            // IPv4-mapped IPv6 ::ffff:a.b.c.d
            boolean ipv4Mapped = true;
            for (int i = 0; i < 10; i++) {
                if (bytes[i] != 0) {
                    ipv4Mapped = false;
                    break;
                }
            }
            if (ipv4Mapped && (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF) {
                byte[] v4 = new byte[] {bytes[12], bytes[13], bytes[14], bytes[15]};
                try {
                    return isForbiddenAddress(InetAddress.getByAddress(v4));
                } catch (UnknownHostException ignored) {
                    return true;
                }
            }
        }
        return false;
    }
}
