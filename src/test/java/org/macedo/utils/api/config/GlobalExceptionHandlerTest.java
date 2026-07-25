package org.macedo.utils.api.config;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Guarda o contrato de erro de VALIDAÇÃO: as três exceções de bean validation
 * (corpo, parâmetro e serviço @Validated) devem devolver 400 no MESMO envelope
 * {@code {"errors": [...]}}. A ausência do handler de
 * {@link HandlerMethodValidationException} foi o que fez a validação de um
 * {@code @NotNull} em {@code @PathVariable} vazar pro {@code /error} (e virar 403
 * vazio com a security barrando o dispatch).
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void methodArgumentNotValid_devolve400ComErrors() {
        FieldError fieldError = new FieldError("proprietarioDto", "email", "E-mail inválido");
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<Map<String, Object>> resp = handler.handleValidation(ex);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).containsEntry("errors", List.of("E-mail inválido"));
    }

    @Test
    void handlerMethodValidation_devolve400ComErrors() {
        HandlerMethodValidationException ex = mock(HandlerMethodValidationException.class);
        DefaultMessageSourceResolvable erro =
                new DefaultMessageSourceResolvable(new String[]{"NotNull"}, "não pode ser nulo");
        doReturn(List.of(erro)).when(ex).getAllErrors();

        ResponseEntity<Map<String, Object>> resp = handler.handleMethodValidation(ex);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).containsEntry("errors", List.of("não pode ser nulo"));
    }

    @Test
    void constraintViolation_devolve400ComErrors() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        when(violation.getMessage()).thenReturn("valor inválido");
        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<Map<String, Object>> resp = handler.handleConstraintViolation(ex);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).containsEntry("errors", List.of("valor inválido"));
    }

    @Test
    void mensagensNulas_saoFiltradas() {
        DefaultMessageSourceResolvable comMensagem =
                new DefaultMessageSourceResolvable(new String[]{"X"}, "ok");
        DefaultMessageSourceResolvable semMensagem =
                new DefaultMessageSourceResolvable(new String[]{"Y"}, (String) null);
        HandlerMethodValidationException ex = mock(HandlerMethodValidationException.class);
        doReturn(List.of(comMensagem, semMensagem)).when(ex).getAllErrors();

        ResponseEntity<Map<String, Object>> resp = handler.handleMethodValidation(ex);

        assertThat(resp.getBody()).containsEntry("errors", List.of("ok"));
    }
}
