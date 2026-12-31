package com.securepay.exception;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void validationErrorsShouldReturnFieldMessages() throws Exception {
        Object target = new Object();
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "request");
        bindingResult.addError(new FieldError(
                "request", "email", "invalid email"));
        Method endpoint = TestEndpoint.class.getDeclaredMethod(
                "handle", String.class);
        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(
                        new org.springframework.core.MethodParameter(endpoint, 0),
                        bindingResult);

        var response = handler.handleValidationException(exception);

        assertEquals(400, response.getStatusCode().value());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals("Validation failed", body.get("message"));
        assertEquals(Map.of("email", "invalid email"), body.get("messages"));
        assertInstanceOf(LocalDateTime.class, body.get("timestamp"));
    }

    @Test
    void responseStatusExceptionShouldPreserveStatusAndReason() {
        var response = handler.handleResponseStatusException(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));

        assertEquals(404, response.getStatusCode().value());
        assertEquals("Not found", response.getBody().get("message"));
    }

    @Test
    void responseStatusExceptionWithoutReasonShouldUseFallback() {
        var response = handler.handleResponseStatusException(
                new ResponseStatusException(HttpStatus.BAD_REQUEST));

        assertEquals("Request failed", response.getBody().get("message"));
    }

    @Test
    void invalidJsonShouldReturnBadRequest() {
        var response = handler.handleInvalidJson(
                org.mockito.Mockito.mock(
                        org.springframework.http.converter
                                .HttpMessageNotReadableException.class));

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Invalid request body",
                response.getBody().get("message"));
    }

    @Test
    void typeMismatchShouldIdentifyInvalidParameter() {
        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "abc", Long.class, "walletId", null,
                        new IllegalArgumentException("not a number"));

        var response = handler.handleTypeMismatch(exception);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Invalid parameter: walletId",
                response.getBody().get("message"));
    }

    @Test
    void constraintViolationShouldReturnBadRequest() {
        var response = handler.handleConstraintViolation(
                new ConstraintViolationException("invalid", java.util.Set.of()));

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Constraint validation failed",
                response.getBody().get("message"));
    }

    @Test
    void dataIntegrityViolationShouldReturnConflict() {
        var response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("constraint"));

        assertEquals(409, response.getStatusCode().value());
        assertEquals("Database constraint violation",
                response.getBody().get("message"));
    }

    @Test
    void unexpectedExceptionShouldReturnGenericServerError() {
        var response = handler.handleGeneralException(
                new IllegalStateException("internal detail"));

        assertEquals(500, response.getStatusCode().value());
        assertEquals("An unexpected error occurred",
                response.getBody().get("message"));
        assertTrue(response.getBody().containsKey("timestamp"));
    }

    private static class TestEndpoint {
        void handle(String value) {
        }
    }
}
