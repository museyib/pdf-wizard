package llc.devlab.app;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Map;

@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> missing(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Unexpected error"));
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<Map<String, String>> invalid(AppException e) {
        log.error("Invalid request", e);
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(HttpMediaTypeException.class)
    public ResponseEntity<Map<String, String>> invalid(HttpMediaTypeException e) {
        log.error("Invalid request", e);
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> invalid(MissingServletRequestPartException e) {
        log.error("Invalid request", e);
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
