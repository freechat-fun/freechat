package fun.freechat.config;

import fun.freechat.util.AppMetaUtils;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Configuration
@Slf4j
@SuppressWarnings("unused")
public class OpenApiConfig {
    private static final Pattern NUMERIC_SUFFIX_PATTERN = Pattern.compile("_\\d+$");
    private static final Pattern PATH_PARAM_PATTERN = Pattern.compile("\\{[^/}]+}");

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    public GlobalOpenApiCustomizer deterministicOperationIdCustomizer() {
        return openApi -> {
            Paths paths = openApi.getPaths();
            if (paths == null || paths.isEmpty()) {
                return;
            }

            Map<String, List<OperationEntry>> grouped = new LinkedHashMap<>();
            paths.forEach((path, pathItem) -> {
                if (pathItem == null) {
                    return;
                }
                pathItem.readOperationsMap().forEach((httpMethod, operation) -> {
                    if (operation == null || operation.getOperationId() == null) {
                        return;
                    }
                    String baseId = stripNumericSuffix(operation.getOperationId());
                    grouped.computeIfAbsent(baseId, key -> new ArrayList<>())
                            .add(new OperationEntry(path, httpMethod, operation));
                });
            });

            grouped.forEach((baseId, entries) -> {
                if (entries.size() <= 1) {
                    return;
                }
                entries.sort(Comparator.comparingInt((OperationEntry e) -> countPathParams(e.path()))
                        .reversed()
                        .thenComparing(Comparator.comparingInt(
                                        (OperationEntry e) -> e.path().length())
                                .reversed())
                        .thenComparing(OperationEntry::path)
                        .thenComparing(e -> e.httpMethod().name()));

                for (int i = 0; i < entries.size(); i++) {
                    String normalizedId = i == 0 ? baseId : baseId + "_" + i;
                    entries.get(i).operation().setOperationId(normalizedId);
                }
            });
        };
    }

    private static String stripNumericSuffix(String operationId) {
        return NUMERIC_SUFFIX_PATTERN.matcher(operationId).replaceFirst("");
    }

    private static int countPathParams(String path) {
        int count = 0;
        var matcher = PATH_PARAM_PATTERN.matcher(path);
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    private record OperationEntry(String path, PathItem.HttpMethod httpMethod, Operation operation) {}

    @Bean
    public OpenAPI customOpenAPI(
            @Value("${auth.token.headerName:#{null}}") String securityHeaderName,
            @Value("${auth.token.parameterName:#{null}}") String securityParameterName) {
        OpenAPI openAPI = new OpenAPI();
        if (securityHeaderName == null && securityParameterName == null) {
            openAPI.components(new Components()
                            .addSecuritySchemes(
                                    "bearerAuth",
                                    new SecurityScheme()
                                            .type(SecurityScheme.Type.HTTP)
                                            .scheme("bearer")))
                    .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
        } else {
            Components components = new Components();
            SecurityRequirement securityRequirement = new SecurityRequirement();
            if (securityHeaderName != null) {
                components.addSecuritySchemes(
                        "SysApiTokenHeader",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(securityHeaderName));
                securityRequirement.addList("SysApiTokenHeader");
            }

            if (securityParameterName != null) {
                components.addSecuritySchemes(
                        "SysApiTokenParameter",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.QUERY)
                                .name(securityParameterName));
                securityRequirement.addList("SysApiTokenParameter");
            }
            openAPI.components(components).addSecurityItem(securityRequirement);
        }

        openAPI.info(new Info()
                        .title("FreeChat OpenAPI Definition")
                        .description(getReadmeContent())
                        .version(AppMetaUtils.getVersion()))
                .addServersItem(new Server().url("/"));

        return openAPI;
    }

    private String getReadmeContent() {
        String path = "/README.md";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = OpenApiConfig.class.getResourceAsStream(path)) {
            if (in == null) {
                return AppMetaUtils.getUrl();
            }
            byte[] data = new byte[512];
            int n;
            while ((n = in.read(data)) != -1) {
                buffer.write(data, 0, n);
            }
        } catch (IOException e) {
            log.error("Failed to load {}", path, e);
            return AppMetaUtils.getUrl();
        }

        return buffer.toString(StandardCharsets.UTF_8);
    }
}
