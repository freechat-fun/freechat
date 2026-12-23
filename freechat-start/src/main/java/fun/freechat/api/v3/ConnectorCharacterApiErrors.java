package fun.freechat.api.v3;

import fun.freechat.service.connectors.ConnectorException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Component("connectorCharacterApiErrorsV3")
@RestControllerAdvice(assignableTypes = CharacterApi.class)
@RequiredArgsConstructor
public class ConnectorCharacterApiErrors {
    private final ConnectorApiErrors errors;

    @ExceptionHandler(ConnectorException.class)
    public ResponseEntity<Map<String, Object>> handle(ConnectorException error) {
        return errors.handle(error);
    }
}
