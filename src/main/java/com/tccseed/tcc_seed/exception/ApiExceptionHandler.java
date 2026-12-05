package com.tccseed.tcc_seed.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(InvalidPasswordResetTokenException.class)
  public ResponseEntity<Map<String, Object>> handleInvalidPasswordResetToken() {
    return ResponseEntity.badRequest()
        .body(Map.of("status", 400, "error", "Link inválido ou expirado."));
  }

  @ExceptionHandler(PasswordResetUnavailableException.class)
  public ResponseEntity<Map<String, Object>> handlePasswordResetUnavailable() {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(Map.of("status", 503, "error", "Recuperação de senha indisponível."));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleInvalidRequest(
      MethodArgumentNotValidException exception) {
    Map<String, String> errors =
        exception.getBindingResult().getFieldErrors().stream()
            .collect(
                Collectors.toMap(
                    error -> error.getField(),
                    error ->
                        error.getDefaultMessage() == null
                            ? "Valor inválido."
                            : error.getDefaultMessage(),
                    (first, ignored) -> first));
    return ResponseEntity.badRequest().body(Map.of("status", 400, "errors", errors));
  }

  @ExceptionHandler(CampoInvalidoException.class)
  public ResponseEntity<Map<String, Object>> handleCampoInvalido(CampoInvalidoException exception) {
    int status = exception.getStatusCode().value();
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "status",
                status,
                "errors",
                Map.of(exception.getCampo(), String.valueOf(exception.getReason()))));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, Object>> handleInvalidArgument() {
    return ResponseEntity.badRequest().body(Map.of("status", 400, "error", "Requisição inválida."));
  }
}
