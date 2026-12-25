package fun.freechat.service.prompt;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import fun.freechat.service.ai.message.ChatMessageJacksonDeserializer;
import fun.freechat.service.ai.message.ChatMessageJacksonSerializer;
import fun.freechat.service.ai.message.ChatMessageListJacksonDeserializer;
import fun.freechat.service.ai.message.ChatMessageListJacksonSerializer;
import java.util.List;
import lombok.Data;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

@Data
public class ChatPromptContent {
    private String system;

    @JsonSerialize(using = ChatMessageJacksonSerializer.class)
    @JsonDeserialize(using = ChatMessageJacksonDeserializer.class)
    private UserMessage messageToSend;

    @JsonSerialize(using = ChatMessageListJacksonSerializer.class)
    @JsonDeserialize(using = ChatMessageListJacksonDeserializer.class)
    private List<ChatMessage> messages;
}
