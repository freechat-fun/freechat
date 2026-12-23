package fun.freechat.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SuppressWarnings("unused")
public class SeoController {
    private static final Pattern SAFE_HOST_PATTERN = Pattern.compile("^[A-Za-z0-9.-]+(?::\\d{1,5})?$");

    private static final List<SitemapEntry> PUBLIC_PAGES = List.of(
            new SitemapEntry("/", "1.0"),
            new SitemapEntry("/w/docs", "0.8"),
            new SitemapEntry("/public/docs/api", "0.7"),
            new SitemapEntry("/privacy-policy", "0.3"));

    @Value("${app.homeUrl:https://freechat.fun}")
    private String defaultHomeUrl;

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robotsTxt(HttpServletRequest request) {
        String baseUrl = resolveBaseUrl(request);
        return """
                User-agent: *
                Allow: /
                Disallow: /api/
                Disallow: /admin/
                Disallow: /private/
                Disallow: /w/login
                Disallow: /w/profile
                Disallow: /w/credentials
                Disallow: /w/chat
                Disallow: /w/prompt/edit/
                Disallow: /w/prompt/task/edit/
                Disallow: /w/character/edit/

                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemapXml(HttpServletRequest request) {
        String baseUrl = resolveBaseUrl(request);
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (SitemapEntry entry : PUBLIC_PAGES) {
            xml.append("  <url>\n");
            xml.append("    <loc>").append(baseUrl).append(entry.path()).append("</loc>\n");
            xml.append("    <priority>").append(entry.priority()).append("</priority>\n");
            xml.append("  </url>\n");
        }
        xml.append("</urlset>\n");
        return xml.toString();
    }

    String resolveBaseUrl(HttpServletRequest request) {
        String scheme = firstHeaderValue(request.getHeader("X-Forwarded-Proto"));
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            scheme = request.getScheme();
        }
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            scheme = "https";
        }

        String host = firstHeaderValue(request.getHeader("X-Forwarded-Host"));
        if (StringUtils.isBlank(host)) {
            host = firstHeaderValue(request.getHeader("Host"));
        }
        if (StringUtils.isBlank(host) && StringUtils.isNotBlank(request.getServerName())) {
            int port = request.getServerPort();
            boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                    || ("https".equalsIgnoreCase(scheme) && port == 443);
            host = (port > 0 && !defaultPort) ? request.getServerName() + ":" + port : request.getServerName();
        }

        if (StringUtils.isNotBlank(host) && SAFE_HOST_PATTERN.matcher(host).matches()) {
            return scheme.toLowerCase() + "://" + host;
        }
        return StringUtils.removeEnd(StringUtils.defaultIfBlank(defaultHomeUrl, "https://freechat.fun"), "/");
    }

    private static String firstHeaderValue(String header) {
        if (StringUtils.isBlank(header)) {
            return null;
        }
        int commaIndex = header.indexOf(',');
        String first = commaIndex >= 0 ? header.substring(0, commaIndex) : header;
        return first.trim();
    }

    private record SitemapEntry(String path, String priority) {}
}
