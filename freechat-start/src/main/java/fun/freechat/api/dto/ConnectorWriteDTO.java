package fun.freechat.api.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import fun.freechat.service.connectors.ConnectorConfiguration;
import fun.freechat.service.connectors.ConnectorException;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

@Getter
@Setter
@JsonDeserialize(using = ConnectorWriteDTO.Deserializer.class)
@Schema(description = "Private remote MCP configuration. Saves validate syntax only; no network requests are made.")
public class ConnectorWriteDTO {
    @Schema(description = "Printable display name, 1–64 characters")
    private String name;

    @Schema(
            allowableValues = {"http", "sse"},
            description = "Remote HTTP or SSE only")
    private String transport;

    @Schema(description = "HTTP(S) base URL, at most 2048 characters; no credentials, query, or fragment")
    private String url;

    @Schema(description = "Timeout in milliseconds, 1000–120000", defaultValue = "60000")
    private Integer timeout;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(
            description =
                    "New header values, HTTPS only. At most 16 headers and 16 KiB total. Values are never returned.")
    private Map<String, String> headers;

    @Schema(
            description =
                    "Stored header names to retain on update; cannot overlap new headers or move to another origin")
    private List<String> keepHeaderNames;

    @Schema(description = "Current revision required on update; omit on create")
    private String expectedRevision;

    @Schema(defaultValue = "true")
    private boolean active = true;

    public ConnectorConfiguration configuration() {
        return new ConnectorConfiguration(name, transport, url, timeout, headers);
    }

    @JsonAnySetter
    public void rejectUnknown(String ignoredName, Object ignoredValue) {
        throw invalid();
    }

    @Override
    public String toString() {
        return "ConnectorWriteDTO[redacted]";
    }

    private static ConnectorException invalid() {
        return new ConnectorException(ConnectorException.Code.CONNECTOR_INVALID_CONFIGURATION);
    }

    /** Reject unknown fields, duplicate keys, and scalar coercions even with the permissive global mapper. */
    public static class Deserializer extends ValueDeserializer<ConnectorWriteDTO> {
        private static final Set<String> FIELDS = Set.of(
                "name", "transport", "url", "timeout", "headers", "keepHeaderNames", "expectedRevision", "active");

        @Override
        public ConnectorWriteDTO deserialize(JsonParser parser, DeserializationContext context)
                throws JacksonException {
            try {
                return parse(parser);
            } catch (ConnectorException | JacksonException ignored) {
                // Drop parser/provider causes and source locations, which may contain submitted secrets.
                throw DatabindException.from((JsonParser) null, "CONNECTOR_INVALID_CONFIGURATION");
            }
        }

        private ConnectorWriteDTO parse(JsonParser parser) throws JacksonException {
            if (parser.currentToken() != JsonToken.START_OBJECT) {
                throw invalid();
            }
            ConnectorWriteDTO dto = new ConnectorWriteDTO();
            Set<String> seenFields = new HashSet<>();
            while (parser.nextToken() != JsonToken.END_OBJECT) {
                if (parser.currentToken() != JsonToken.PROPERTY_NAME) {
                    throw invalid();
                }
                String field = parser.currentName();
                if (!FIELDS.contains(field) || !seenFields.add(field)) {
                    throw invalid();
                }
                JsonToken token = parser.nextToken();
                switch (field) {
                    case "name" -> dto.name = readNullableString(parser, token);
                    case "transport" -> dto.transport = readNullableString(parser, token);
                    case "url" -> dto.url = readNullableString(parser, token);
                    case "expectedRevision" -> dto.expectedRevision = readNullableString(parser, token);
                    case "timeout" -> {
                        if (token != JsonToken.VALUE_NULL) {
                            if (token != JsonToken.VALUE_NUMBER_INT) {
                                throw invalid();
                            }
                            long val = parser.getLongValue();
                            if (val < Integer.MIN_VALUE || val > Integer.MAX_VALUE) {
                                throw invalid();
                            }
                            dto.timeout = (int) val;
                        }
                    }
                    case "active" -> {
                        if (token != JsonToken.VALUE_TRUE && token != JsonToken.VALUE_FALSE) {
                            throw invalid();
                        }
                        dto.active = token == JsonToken.VALUE_TRUE;
                    }
                    case "headers" -> {
                        if (token != JsonToken.VALUE_NULL) {
                            if (token != JsonToken.START_OBJECT) {
                                throw invalid();
                            }
                            dto.headers = new LinkedHashMap<>();
                            Set<String> seen = new HashSet<>();
                            while (parser.nextToken() != JsonToken.END_OBJECT) {
                                if (parser.currentToken() != JsonToken.PROPERTY_NAME || dto.headers.size() >= 16) {
                                    throw invalid();
                                }
                                String key = parser.currentName();
                                if (!seen.add(key.toLowerCase(Locale.ROOT))) {
                                    throw invalid();
                                }
                                if (parser.nextToken() != JsonToken.VALUE_STRING) {
                                    throw invalid();
                                }
                                dto.headers.put(key, parser.getString());
                            }
                        }
                    }
                    case "keepHeaderNames" -> {
                        if (token != JsonToken.VALUE_NULL) {
                            if (token != JsonToken.START_ARRAY) {
                                throw invalid();
                            }
                            dto.keepHeaderNames = new ArrayList<>();
                            Set<String> seen = new HashSet<>();
                            JsonToken elem;
                            while ((elem = parser.nextToken()) != JsonToken.END_ARRAY) {
                                if (elem != JsonToken.VALUE_STRING || dto.keepHeaderNames.size() >= 16) {
                                    throw invalid();
                                }
                                String name = parser.getString();
                                if (!seen.add(name.toLowerCase(Locale.ROOT))) {
                                    throw invalid();
                                }
                                dto.keepHeaderNames.add(name);
                            }
                        }
                    }
                    default -> throw invalid();
                }
            }
            return dto;
        }

        private static String readNullableString(JsonParser parser, JsonToken token) throws JacksonException {
            if (token == JsonToken.VALUE_NULL) {
                return null;
            }
            if (token != JsonToken.VALUE_STRING) {
                throw invalid();
            }
            return parser.getString();
        }
    }
}
