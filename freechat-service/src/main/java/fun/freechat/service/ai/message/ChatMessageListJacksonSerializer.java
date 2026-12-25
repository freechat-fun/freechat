package fun.freechat.service.ai.message;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

public class ChatMessageListJacksonSerializer extends ValueSerializer<List<ChatMessage>> {
    @Override
    public void serialize(List<ChatMessage> messages, JsonGenerator gen, SerializationContext serializers)
            throws JacksonException {
        gen.writeString(ChatMessageSerializer.messagesToJson(messages));
    }
}
