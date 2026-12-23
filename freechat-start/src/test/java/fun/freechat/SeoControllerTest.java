package fun.freechat;

import static org.assertj.core.api.Assertions.assertThat;

import fun.freechat.web.SeoController;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class SeoControllerTest {
    private final SeoController controller = new SeoController();

    @Test
    void robotsTxtUsesForwardedHostAndProto() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/robots.txt");
        request.setScheme("http");
        request.setServerName("10.0.0.1");
        request.setServerPort(8080);
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("X-Forwarded-Host", "freechat.fun");

        String body = controller.robotsTxt(request);

        assertThat(body).contains("User-agent: *");
        assertThat(body).contains("Allow: /");
        assertThat(body).contains("Disallow: /api/");
        assertThat(body).contains("Sitemap: https://freechat.fun/sitemap.xml");
    }

    @Test
    void sitemapXmlMatchesRequestHostAndListsPublicRoutes() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/sitemap.xml");
        request.setScheme("http");
        request.setServerName("10.0.0.1");
        request.setServerPort(8080);
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("Host", "www.freechat.fun");

        String xml = controller.sitemapXml(request);

        assertThat(xml).contains("<loc>https://www.freechat.fun/</loc>");
        assertThat(xml).contains("<loc>https://www.freechat.fun/w/docs</loc>");
        assertThat(xml).contains("<loc>https://www.freechat.fun/public/docs/api</loc>");
        assertThat(xml).contains("<loc>https://www.freechat.fun/privacy-policy</loc>");
        assertThat(xml).doesNotContain("/w/login");
        assertThat(xml).doesNotContain("/w/chat");
    }

    @Test
    void invalidHostHeaderFallsBackSafely() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/sitemap.xml");
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("X-Forwarded-Host", "evil.example/injected");

        String xml = controller.sitemapXml(request);

        assertThat(xml).contains("<loc>https://freechat.fun/</loc>");
        assertThat(xml).doesNotContain("evil.example");
    }
}
