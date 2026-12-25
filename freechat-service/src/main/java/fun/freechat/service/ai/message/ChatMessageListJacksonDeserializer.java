package fun.freechat.service.ai.message;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class ChatMessageListJacksonDeserializer extends ValueDeserializer<List<ChatMessage>> {
    @Override
    public List<ChatMessage> deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        return ChatMessageDeserializer.messagesFromJson(parser.getString());
    }
}
