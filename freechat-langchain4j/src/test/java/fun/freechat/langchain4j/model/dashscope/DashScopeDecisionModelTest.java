package fun.freechat.langchain4j.model.dashscope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.ScaleQuestion;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.ScaleAnswer;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class DashScopeDecisionModelTest {

    @Test
    void normalizeBaseUrlHandlesWorkspaceHostAndSuffixes() {
        assertEquals(
                "https://ws-abc.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1",
                DashScopeDecisionModel.normalizeBaseUrl("ws-abc.ap-southeast-1.maas.aliyuncs.com"));
        assertEquals(
                "https://ws-abc.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1",
                DashScopeDecisionModel.normalizeBaseUrl(
                        "https://ws-abc.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1/systemone"));
        assertEquals(
                "https://ws-abc.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1",
                DashScopeDecisionModel.normalizeBaseUrl(
                        "https://ws-abc.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1/chat/completions/"));
        assertEquals("https://dashscope.aliyuncs.com/compatible-mode/v1", DashScopeDecisionModel.normalizeBaseUrl(""));
    }

    @Test
    void doDecideParsesSystemOneProbabilitiesAndNoul() throws Exception {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();
        AtomicReference<String> capturedBody = new AtomicReference<>();
        AtomicReference<URI> validatedUri = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/compatible-mode/v1/systemone", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedPath.set(exchange.getRequestURI().getPath());
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String resp = """
                    {
                      "model": "decision-model",
                      "request_id": "req-123",
                      "answers": {
                        "dopamine_delta": {
                          "type": "score",
                          "score": 3.5,
                          "confidence": 0.88,
                          "probabilities": {"0": 0.0, "1": 0.05, "2": 0.10, "3": 0.35, "4": 0.50}
                        },
                        "warm_positive_cue": {
                          "type": "noul",
                          "noul": 0.91
                        }
                      },
                      "usage": {"input_tokens": 120, "output_tokens": 20, "total_tokens": 140}
                    }
                    """;
            byte[] bytes = resp.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/compatible-mode/v1";
            DashScopeDecisionModel model = DashScopeDecisionModel.builder()
                    .apiKey("sk-test-token")
                    .baseUrl(baseUrl)
                    .modelName("decision-model")
                    .timeout(Duration.ofSeconds(5))
                    .preConnectValidator(validatedUri::set)
                    .build();

            DecisionRequest request = DecisionRequest.builder()
                    .input("Latest user message: I got the offer!")
                    .question("dopamine_delta", ScaleQuestion.from("Dopamine shift?", List.of("0", "1", "2", "3", "4")))
                    .question("warm_positive_cue", YesNoQuestion.from("Warm positive?"))
                    .build();

            DecisionResponse response = model.decide(request);
            assertEquals("Bearer sk-test-token", capturedAuth.get());
            assertEquals("/compatible-mode/v1/systemone", capturedPath.get());
            assertNotNull(validatedUri.get());
            assertTrue(capturedBody.get().contains("\"type\":\"score\""));
            assertTrue(capturedBody.get().contains("\"type\":\"noul\""));

            ScaleAnswer scale = response.scale("dopamine_delta");
            assertEquals(3.5, scale.mean(), 1e-6);
            assertEquals(0.88, scale.confidence(), 1e-6);
            assertEquals(5, scale.probabilities().size());
            assertEquals(0.10, scale.probabilities().get(2), 1e-6);

            YesNoAnswer yesNo = response.yesNo("warm_positive_cue");
            assertEquals(0.91, yesNo.probability(), 1e-6);
            assertNotNull(response.tokenUsage());
            assertEquals(140, response.tokenUsage().totalTokenCount());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void doesNotFollowHttpRedirects() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/systemone", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://169.254.169.254/latest/meta-data/");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
            DashScopeDecisionModel model = DashScopeDecisionModel.builder()
                    .apiKey("sk-test")
                    .baseUrl(baseUrl)
                    .timeout(Duration.ofSeconds(3))
                    .build();

            DecisionRequest request = DecisionRequest.builder()
                    .input("hello")
                    .question("q", YesNoQuestion.from("yes?"))
                    .build();

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> model.decide(request));
            assertTrue(ex.getMessage().contains("HTTP 302"));
        } finally {
            server.stop(0);
        }
    }
}
