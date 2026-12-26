package com.coffee.pos.config;

import com.coffee.pos.dto.CommonResponse;
import com.coffee.pos.enums.CommonStatus;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 將例外統一轉成 CommonResponse，用戶端輸入錯誤回 4xx，且不外洩內部細節。 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String message =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(e -> e.getField() + " " + e.getDefaultMessage())
                        .sorted()
                        .collect(Collectors.joining("; "));
        return new ResponseEntity<>(failed(message), headers, status);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String message = resolved != null ? resolved.getReasonPhrase() : "Request failed";
        return new ResponseEntity<>(failed(message), headers, status);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<CommonResponse> handleUnknownSortField(PropertyReferenceException ex) {
        return new ResponseEntity<>(
                failed("Unknown sort field: " + ex.getPropertyName()), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CommonResponse> handleConflict(DataIntegrityViolationException ex) {
        String constraint =
                ex.getCause() instanceof ConstraintViolationException cve
                        ? cve.getConstraintName()
                        : "unknown";
        log.warn("Data integrity violation, constraint = {}", constraint);
        return new ResponseEntity<>(
                failed("Data conflicts with an existing record or constraint"),
                HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<CommonResponse> handleApiException(ApiException ex) {
        return new ResponseEntity<>(failed(ex.getMessage()), ex.getStatus());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonResponse> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return new ResponseEntity<>(
                failed("Internal Server Error"), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static CommonResponse failed(String message) {
        return new CommonResponse(message, CommonStatus.FAILED);
    }
}
