package fun.freechat.service.tools;

import tools.jackson.databind.JsonNode;

public interface BuiltinTool {
    ToolDefinition definition();

    String execute(JsonNode arguments, ToolContext context) throws Exception;
}
