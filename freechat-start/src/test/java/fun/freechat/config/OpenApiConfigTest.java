package fun.freechat.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.junit.jupiter.api.Test;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;

class OpenApiConfigTest {
    private final GlobalOpenApiCustomizer customizer = new OpenApiConfig().deterministicOperationIdCustomizer();

    @Test
    void assignsDeterministicOperationIdsByDescendingPathParamCount() {
        OpenAPI openApi = new OpenAPI()
                .paths(new Paths()
                        .addPathItem(
                                "/api/v3/account/token",
                                new PathItem().post(new Operation().operationId("createToken")))
                        .addPathItem(
                                "/api/v3/account/token/{duration}",
                                new PathItem().post(new Operation().operationId("createToken_1")))
                        .addPathItem(
                                "/api/v3/chat/messages/{chatId}",
                                new PathItem().get(new Operation().operationId("listMessages_1")))
                        .addPathItem(
                                "/api/v3/chat/messages/{chatId}/{limit}",
                                new PathItem().get(new Operation().operationId("listMessages_2")))
                        .addPathItem(
                                "/api/v3/chat/messages/{chatId}/{limit}/{offset}",
                                new PathItem().get(new Operation().operationId("listMessages")))
                        .addPathItem(
                                "/api/v3/character/publish/{characterId}",
                                new PathItem().post(new Operation().operationId("publishCharacter")))
                        .addPathItem(
                                "/api/v3/character/publish/{characterId}/{visibility}",
                                new PathItem().post(new Operation().operationId("publishCharacter_1")))
                        .addPathItem(
                                "/api/v3/account/details",
                                new PathItem().get(new Operation().operationId("getUserDetails"))));

        customizer.customise(openApi);

        assertThat(openApi.getPaths()
                        .get("/api/v3/account/token/{duration}")
                        .getPost()
                        .getOperationId())
                .isEqualTo("createToken");
        assertThat(openApi.getPaths().get("/api/v3/account/token").getPost().getOperationId())
                .isEqualTo("createToken_1");

        assertThat(openApi.getPaths()
                        .get("/api/v3/chat/messages/{chatId}/{limit}/{offset}")
                        .getGet()
                        .getOperationId())
                .isEqualTo("listMessages");
        assertThat(openApi.getPaths()
                        .get("/api/v3/chat/messages/{chatId}/{limit}")
                        .getGet()
                        .getOperationId())
                .isEqualTo("listMessages_1");
        assertThat(openApi.getPaths()
                        .get("/api/v3/chat/messages/{chatId}")
                        .getGet()
                        .getOperationId())
                .isEqualTo("listMessages_2");

        assertThat(openApi.getPaths()
                        .get("/api/v3/character/publish/{characterId}/{visibility}")
                        .getPost()
                        .getOperationId())
                .isEqualTo("publishCharacter");
        assertThat(openApi.getPaths()
                        .get("/api/v3/character/publish/{characterId}")
                        .getPost()
                        .getOperationId())
                .isEqualTo("publishCharacter_1");

        assertThat(openApi.getPaths().get("/api/v3/account/details").getGet().getOperationId())
                .isEqualTo("getUserDetails");
    }

    @Test
    void leavesSingletonOperationIdsUntouchedEvenWithNumericSuffix() {
        OpenAPI openApi = new OpenAPI()
                .paths(new Paths()
                        .addPathItem(
                                "/api/v3/custom/endpoint",
                                new PathItem().get(new Operation().operationId("customOp_1"))));

        customizer.customise(openApi);

        assertThat(openApi.getPaths().get("/api/v3/custom/endpoint").getGet().getOperationId())
                .isEqualTo("customOp_1");
    }
}
