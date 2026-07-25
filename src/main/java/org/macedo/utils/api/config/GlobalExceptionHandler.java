package org.macedo.utils.api.config;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.macedo.utils.persistence.exception.DaoException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tratamento global de exceções para APIs REST.
 *
 * <p>Trata automaticamente:
 * <ul>
 *   <li>{@link MethodArgumentNotValidException} → 400 (validação de {@code @Valid @RequestBody})</li>
 *   <li>{@link HandlerMethodValidationException} → 400 (validação de PARÂMETRO do método:
 *       {@code @NotNull} em {@code @PathVariable}, {@code @Min} em {@code @RequestParam}, etc.)</li>
 *   <li>{@link ConstraintViolationException} → 400 (validação em serviços {@code @Validated})</li>
 *   <li>{@link DaoException} → 400 (erros de negócio/validação)</li>
 *   <li>{@link EntityNotFoundException} → 404</li>
 *   <li>{@link BadCredentialsException} → 401</li>
 * </ul>
 *
 * <p>As três primeiras devolvem o MESMO envelope {@code {"errors": [mensagens]}} — as
 * mensagens já vêm resolvidas por i18n (o {@code MessageSource} está plugado no
 * validador via {@code I18nValidationConfig}), respeitando o {@code LocaleContextHolder}.</p>
 *
 * <p><b>Por que {@code HandlerMethodValidationException} é tratado à parte:</b> desde o
 * Spring Framework 6.1, a validação de constraints DIRETO no parâmetro do handler
 * (um {@code @NotNull} num {@code @PathVariable}, por exemplo) deixou de vir como
 * {@link MethodArgumentNotValidException} e passou a vir como
 * {@link HandlerMethodValidationException} — um tipo que NÃO estende o anterior. Sem
 * este handler a exceção fica sem tratamento e o Spring faz forward pro {@code /error},
 * devolvendo um corpo genérico (ou, se o {@code ERROR} dispatch estiver barrado pela
 * security, um <b>403 de corpo vazio</b> que mascara a validação). Mantê-los no mesmo
 * envelope evita que o mesmo endpoint responda formatos diferentes conforme onde a
 * validação falhou.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getDefaultMessage())
                .filter(Objects::nonNull)
                .toList();
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> handleMethodValidation(HandlerMethodValidationException ex) {
        List<String> errors = ex.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .toList();
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> errors = ex.getConstraintViolations().stream()
                .map(cv -> cv.getMessage())
                .filter(Objects::nonNull)
                .toList();
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }

    @ExceptionHandler(DaoException.class)
    public ResponseEntity<Map<String, String>> handleDaoException(DaoException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : ex.getMessageKey()));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleEntityNotFound(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Not found"));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", ex.getMessage()));
    }
}
