package fun.freechat.service.chat.impl;

import static org.junit.jupiter.api.Assertions.*;

import dev.langchain4j.data.image.Image;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.service.Result;
import fun.freechat.service.ai.AiModelFactory;
import fun.freechat.service.common.FileStore;
import fun.freechat.service.common.ShortLinkService;
import fun.freechat.service.util.StoreUtils;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

class ImageModelAdapterAndParserTest {

    private static final byte[] PNG_HEADER_BYTES =
            new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02};
    private static final byte[] JPEG_HEADER_BYTES = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    private FileStore previousFileStore;

    @BeforeEach
    void capturePreviousFileStore() {
        previousFileStore = StoreUtils.defaultFileStore();
    }

    @AfterEach
    void restorePreviousFileStore() {
        bindFileStore(previousFileStore);
    }

    private static void bindFileStore(FileStore fileStore) {
        ApplicationContext ctx = (ApplicationContext) Proxy.newProxyInstance(
                ApplicationContext.class.getClassLoader(),
                new Class<?>[] {ApplicationContext.class},
                (proxy, method, args) -> {
                    if ("getBean".equals(method.getName())) {
                        return fileStore;
                    }
                    return null;
                });
        new StoreUtils().setApplicationContext(ctx);
    }

    @Test
    void factoryConstructsOpenAiAndGoogleAiImageChatModels() {
        ChatModel openAiModel = AiModelFactory.createOpenAiImageChatModel(
                "sk-test-key",
                "gpt-image-2",
                Map.of(
                        "size", "1024x1536",
                        "quality", "high",
                        "outputFormat", "png",
                        "moderation", "low"));
        assertNotNull(openAiModel);

        ChatModel googleAiModel = AiModelFactory.createGoogleAiImageChatModel(
                "AIza-test-key",
                "gemini-3.1-flash-image",
                Map.of(
                        "aspectRatio", "9:16",
                        "imageSize", "2K"));
        assertNotNull(googleAiModel);
    }

    @Test
    void adapterDelegatesTextOnlyPromptToGenerate() {
        String encodedPng = Base64.getEncoder().encodeToString(PNG_HEADER_BYTES);
        Image generatedImage =
                Image.builder().base64Data(encodedPng).mimeType("image/png").build();

        AtomicReference<String> capturedPrompt = new AtomicReference<>();
        AtomicInteger editCalls = new AtomicInteger();

        ImageModel delegate = new ImageModel() {
            @Override
            public Response<Image> generate(String prompt) {
                capturedPrompt.set(prompt);
                return Response.from(generatedImage);
            }

            @Override
            public Response<Image> edit(Image image, String prompt) {
                editCalls.incrementAndGet();
                return Response.from(generatedImage);
            }
        };

        ChatModel adapted = AiModelFactory.adaptImageModelToChatModel(delegate);
        ChatResponse response = adapted.chat(ChatRequest.builder()
                .messages(List.of(UserMessage.from("A sunny beach portrait")))
                .build());

        assertNotNull(response);
        assertNotNull(response.aiMessage());
        assertEquals(1, response.aiMessage().images().size());
        assertEquals(encodedPng, response.aiMessage().images().getFirst().base64Data());
        assertEquals("A sunny beach portrait", capturedPrompt.get());
        assertEquals(0, editCalls.get());
    }

    @Test
    void adapterResolvesLocalPublicImageUrlAndDelegatesToEdit() {
        InMemoryFileStore store = new InMemoryFileStore();
        String subPath = "user-1/character/picture/char-1/ref.jpg";
        store.files.put(StoreUtils.PUBLIC_DIR + subPath, JPEG_HEADER_BYTES);
        bindFileStore(store);

        String encodedKey = Base64.getUrlEncoder().encodeToString(subPath.getBytes(StandardCharsets.UTF_8));
        URI localUrl = URI.create("http://127.0.0.1:8080/public/image/" + encodedKey);

        AtomicReference<Image> capturedRef = new AtomicReference<>();
        AtomicReference<String> capturedPrompt = new AtomicReference<>();
        AtomicInteger generateCalls = new AtomicInteger();

        Image editedImage = Image.builder()
                .base64Data(Base64.getEncoder().encodeToString(PNG_HEADER_BYTES))
                .mimeType("image/png")
                .build();

        ImageModel delegate = new ImageModel() {
            @Override
            public Response<Image> generate(String prompt) {
                generateCalls.incrementAndGet();
                return Response.from(editedImage);
            }

            @Override
            public Response<Image> edit(Image image, String prompt) {
                capturedRef.set(image);
                capturedPrompt.set(prompt);
                return Response.from(editedImage);
            }
        };

        ChatModel adapted = AiModelFactory.adaptImageModelToChatModel(delegate);
        UserMessage multimodal = UserMessage.from(
                TextContent.from("Wearing a red scarf"), ImageContent.from(localUrl, ImageContent.DetailLevel.HIGH));
        ChatResponse response =
                adapted.chat(ChatRequest.builder().messages(List.of(multimodal)).build());

        assertNotNull(response);
        assertEquals(1, response.aiMessage().images().size());
        assertEquals(0, generateCalls.get());
        assertEquals("Wearing a red scarf", capturedPrompt.get());
        assertNotNull(capturedRef.get());
        assertEquals(
                Base64.getEncoder().encodeToString(JPEG_HEADER_BYTES),
                capturedRef.get().base64Data());
        assertEquals("image/jpeg", capturedRef.get().mimeType());
    }

    @Test
    void parserSavesBase64ImageAndShortensUrl() {
        InMemoryFileStore store = new InMemoryFileStore();
        bindFileStore(store);

        ShortLinkService shortLinkService = new ShortLinkService() {
            @Override
            public String shorten(String path, java.time.temporal.TemporalAmount duration) {
                return "abc123";
            }

            @Override
            public String extract(String token) {
                return null;
            }
        };

        String encodedJpeg = Base64.getEncoder().encodeToString(JPEG_HEADER_BYTES);
        Image imgWithoutMime = Image.builder().base64Data(encodedJpeg).build();
        AiMessage aiMessage = AiMessage.builder()
                .text("")
                .attributes(Map.of(AiMessage.GENERATED_IMAGES_KEY, List.of(imgWithoutMime)))
                .build();
        Result<AiMessage> result =
                Result.<AiMessage>builder().content(aiMessage).build();

        ImageContentParser parser = new ImageContentParser();
        Content parsed = parser.parse("chat-42", "https://freechat.fun", shortLinkService, result);

        assertInstanceOf(TextContent.class, parsed);
        assertEquals("https://freechat.fun/s/abc123", ((TextContent) parsed).text());
        assertEquals(1, store.files.size());
        String savedPath = store.files.keySet().iterator().next();
        assertTrue(savedPath.startsWith("public/chat/files/chat-42/"));
        assertTrue(savedPath.endsWith(".jpg"));
        assertArrayEquals(JPEG_HEADER_BYTES, store.files.get(savedPath));
    }

    @Test
    void parserReturnsEmptyTextWhenNoImagePresent() {
        ImageContentParser parser = new ImageContentParser();
        ShortLinkService shortLinkService = new ShortLinkService() {
            @Override
            public String shorten(String path, java.time.temporal.TemporalAmount duration) {
                return "unused";
            }

            @Override
            public String extract(String token) {
                return null;
            }
        };

        Content parsedNull = parser.parse("chat-1", "https://freechat.fun", shortLinkService, null);
        assertEquals("", ((TextContent) parsedNull).text());

        Result<AiMessage> emptyResult =
                Result.<AiMessage>builder().content(AiMessage.from("no image")).build();
        Content parsedEmpty = parser.parse("chat-1", "https://freechat.fun", shortLinkService, emptyResult);
        assertEquals("", ((TextContent) parsedEmpty).text());
    }

    private static final class InMemoryFileStore implements FileStore {
        final Map<String, byte[]> files = new HashMap<>();

        @Override
        public Path toPath(String path) {
            return Path.of(path);
        }

        @Override
        public void close() {}

        @Override
        public long size(String path) {
            byte[] data = files.get(path);
            return data == null ? 0 : data.length;
        }

        @Override
        public List<String> list(String path, String regex, boolean recursive) {
            return List.of();
        }

        @Override
        public void createDirectories(String path) {}

        @Override
        public long write(String path, InputStream stream, Long contentLength, java.time.Instant lastModified)
                throws IOException {
            byte[] data = stream.readAllBytes();
            files.put(path, data);
            return data.length;
        }

        @Override
        public long write(String path, byte[] bytes, java.time.Instant lastModified) {
            files.put(path, bytes);
            return bytes.length;
        }

        @Override
        public java.io.OutputStream newOutputStream(String path) {
            return new java.io.ByteArrayOutputStream() {
                @Override
                public void close() {
                    files.put(path, toByteArray());
                }
            };
        }

        @Override
        public InputStream newInputStream(String path) {
            return new java.io.ByteArrayInputStream(files.getOrDefault(path, new byte[0]));
        }

        @Override
        public boolean exists(String path) {
            return files.containsKey(path);
        }

        @Override
        public boolean isRegularFile(String path) {
            return files.containsKey(path);
        }

        @Override
        public void writeRegularFile(String path, byte[] bytes) {
            files.put(path, bytes);
        }

        @Override
        public void delete(String path) {
            files.remove(path);
        }

        @Override
        public long getLastModifiedTime(String path) {
            return 0;
        }

        @Override
        public void setLastModifiedTime(String path, long lastModifiedTime) {}
    }
}
