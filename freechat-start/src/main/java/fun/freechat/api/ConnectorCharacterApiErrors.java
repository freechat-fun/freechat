package fun.freechat.api;

import fun.freechat.service.connectors.ConnectorException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @deprecated Replaced by {@link fun.freechat.api.v3.ConnectorCharacterApiErrors}. Scheduled for removal in v3.1.
 */
@Deprecated(since = "3.0.0", forRemoval = true)
@RestControllerAdvice(assignableTypes = CharacterApi.class)
@RequiredArgsConstructor
public class ConnectorCharacterApiErrors {
    private final ConnectorApiErrors errors;

    @ExceptionHandler(ConnectorException.class)
    public ResponseEntity<Map<String, Object>> handle(ConnectorException error) {
        return errors.handle(error);
    }
}
