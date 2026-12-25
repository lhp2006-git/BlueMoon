package com.bluemoon.common.exception;

import com.bluemoon.common.api.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleAppExceptions_shouldReturnMatchingHttpStatus() {
        ResponseEntity<ApiResponse<Void>> notFound = handler.handleAppException(new ResourceNotFoundException("Apartment not found"));
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFound.getBody()).isNotNull();
        assertThat(notFound.getBody().success()).isFalse();
        assertThat(notFound.getBody().code()).isEqualTo("NOT_FOUND");
        assertThat(notFound.getBody().message()).isEqualTo("Apartment not found");

        assertThat(handler.handleAppException(new BadRequestException("Invalid date range")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(handler.handleAppException(new ConflictException("Duplicate email")).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(handler.handleAppException(new UnauthorizedException("Invalid token")).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(handler.handleAppException(new ForbiddenException("Insufficient permissions")).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleValidation_shouldReturnFieldErrorList() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Email format is invalid"));
        bindingResult.addError(new FieldError("request", "areaM2", "Area must be greater than 0"));

        Method dummyMethod = GlobalExceptionHandlerTest.class.getDeclaredMethod("dummyEndpoint", String.class);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(
                new MethodParameter(dummyMethod, 0), bindingResult);

        ResponseEntity<ApiResponse<Void>> response = handler.handleValidation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().code()).isEqualTo("VALIDATION_ERROR");
        assertThat(response.getBody().errors()).hasSize(2);
        assertThat(response.getBody().errors().get(0).field()).isEqualTo("email");
        assertThat(response.getBody().errors().get(1).field()).isEqualTo("areaM2");
    }

    @Test
    void handleUnexpectedAndDataIntegrity_shouldNotLeakInternalDetails() {
        ResponseEntity<ApiResponse<Void>> conflict = handler.handleDataIntegrity(
                new DataIntegrityViolationException("duplicate key value violates unique constraint uq_users__email"));
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(conflict.getBody()).isNotNull();
        assertThat(conflict.getBody().message()).doesNotContain("uq_users__email");

        ResponseEntity<ApiResponse<Void>> internal = handler.handleUnexpected(
                new RuntimeException("Sensitive SQL password or stack detail"));
        assertThat(internal.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(internal.getBody()).isNotNull();
        assertThat(internal.getBody().message()).isEqualTo("Unexpected server error");
        assertThat(internal.getBody().message()).doesNotContain("Sensitive");
    }

    @SuppressWarnings("unused")
    private void dummyEndpoint(String arg) {
    }
}
