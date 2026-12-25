package fun.freechat.service.ai.message;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

public class ChatMessageJacksonSerializer extends ValueSerializer<ChatMessage> {
    @Override
    public void serialize(ChatMessage message, JsonGenerator gen, SerializationContext serializers)
            throws JacksonException {
        gen.writeString(ChatMessageSerializer.messageToJson(message));
    }
}
