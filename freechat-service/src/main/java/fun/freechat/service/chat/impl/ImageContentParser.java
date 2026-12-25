package fun.freechat.service.chat.impl;

import static fun.freechat.service.util.StoreUtils.PUBLIC_DIR;
import static fun.freechat.service.util.StoreUtils.defaultFileStore;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.data.image.Image;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.V;
import fun.freechat.service.common.FileStore;
import fun.freechat.service.common.ShortLinkService;
import fun.freechat.util.HttpUtils;
import fun.freechat.util.IdUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ImageContentParser {
    private static final Logger log = LoggerFactory.getLogger(ImageContentParser.class);

    private static final String IMAGE_MIME_PREFIX = "image/";

    @Agent(outputKey = "imageResult")
    public Content parse(
            @V("chatId") String chatId,
            @V("homeUrl") String homeUrl,
            @V("shortLinkService") ShortLinkService shortLinkService,
            @V("generatedImage") Result<AiMessage> result) {
        Image image = extractFirstImage(result == null ? null : result.content());
        if (image == null) {
            return TextContent.from("");
        }

        String url = "";
        if (StringUtils.isNotBlank(image.base64Data())) {
            url = saveBase64Image(image.base64Data(), image.mimeType(), chatId, homeUrl, shortLinkService);
        } else if (image.url() != null) {
            url = transferUrl(image.url().toString(), chatId, homeUrl, shortLinkService);
        }

        return TextContent.from(url);
    }

    @SuppressWarnings("unchecked")
    private static Image extractFirstImage(AiMessage message) {
        if (message == null) {
            return null;
        }
        if (CollectionUtils.isNotEmpty(message.images())) {
            return message.images().getFirst();
        }
        if (message.attributes() != null
                && message.attributes().get(AiMessage.GENERATED_IMAGES_KEY) instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Image img) {
                    return img;
                }
            }
        }
        return null;
    }

    private static String saveBase64Image(
            String base64Data, String mimeType, String chatId, String homeUrl, ShortLinkService shortLinkService) {
        if (StringUtils.isBlank(base64Data)) {
            return "";
        }
        byte[] content;
        try {
            content = Base64.getDecoder().decode(base64Data.trim());
        } catch (IllegalArgumentException e) {
            log.warn("Failed to decode generated base64 image for chat {}", chatId, e);
            return "";
        }
        if (content.length == 0) {
            return "";
        }
        String extension =
                Optional.ofNullable(imageExtensionFromContentType(mimeType)).orElseGet(() -> sniffExtension(content));
        return persistBytes(content, extension, chatId, homeUrl, shortLinkService, "");
    }

    private static String transferUrl(
            String temporaryUrl, String chatId, String homeUrl, ShortLinkService shortLinkService) {
        if (StringUtils.isBlank(temporaryUrl)) {
            return temporaryUrl;
        }

        HttpUtils.DownloadResult downloaded = HttpUtils.download(temporaryUrl);
        if (downloaded == null || downloaded.content() == null || downloaded.content().length == 0) {
            return temporaryUrl;
        }

        String extension = imageExtensionFromContentType(downloaded.contentType());
        if (extension == null) {
            // Not an image, do not save.
            return temporaryUrl;
        }

        return persistBytes(downloaded.content(), extension, chatId, homeUrl, shortLinkService, temporaryUrl);
    }

    private static String persistBytes(
            byte[] content,
            String extension,
            String chatId,
            String homeUrl,
            ShortLinkService shortLinkService,
            String fallbackUrl) {
        String targetDir = PUBLIC_DIR + "chat/files/" + chatId;
        String targetFile = targetDir + "/" + IdUtils.newShortId() + "." + extension;
        FileStore fileStore = defaultFileStore();
        try {
            if (!fileStore.exists(targetDir)) {
                fileStore.createDirectories(targetDir);
            }
            fileStore.write(targetFile, content);
            String targetUrl = fileStore.getShareUrl(targetFile, Integer.MAX_VALUE);
            if (StringUtils.isBlank(targetUrl)) {
                String subPath = targetFile.substring(PUBLIC_DIR.length());
                String key = Base64.getUrlEncoder().encodeToString(subPath.getBytes(StandardCharsets.UTF_8));
                String targetPath = "/public/image/" + key;
                try {
                    // use short link to reduce token usage
                    targetPath = shortLinkService.shorten("/public/image/" + key);
                    targetUrl = "%s/s/%s".formatted(homeUrl, targetPath);
                } catch (Exception e) {
                    log.warn("Failed to shorten path: {}", targetPath);
                    targetUrl = homeUrl + targetPath;
                }
            }
            return targetUrl;
        } catch (IOException e) {
            log.warn("Failed to save generated image to {}", targetFile, e);
            return fallbackUrl;
        }
    }

    private static String sniffExtension(byte[] bytes) {
        if (bytes != null && bytes.length >= 4) {
            if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
                return "png";
            }
            if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
                return "jpg";
            }
            if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F') {
                return "webp";
            }
        }
        return "png";
    }

    private static String imageExtensionFromContentType(String contentType) {
        if (StringUtils.isBlank(contentType)) {
            return null;
        }
        String type = contentType.toLowerCase();
        int sep = type.indexOf(';');
        if (sep >= 0) {
            type = type.substring(0, sep).trim();
        }
        if (!type.startsWith(IMAGE_MIME_PREFIX)) {
            return null;
        }
        String subtype = type.substring(IMAGE_MIME_PREFIX.length()).trim();
        if (subtype.isEmpty()) {
            return null;
        }
        return switch (subtype) {
            case "jpeg" -> "jpg";
            case "svg+xml" -> "svg";
            case "x-icon", "vnd.microsoft.icon" -> "ico";
            default -> subtype;
        };
    }
}
