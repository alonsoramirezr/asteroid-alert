package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.domain.model.exception.DomainException;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.ErrorResponse;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(DomainException e) {
        return ResponseEntity
                .status(e.getHttpStatus())
                .body(new ErrorResponse(e.getMessage(), e.getErrorCode()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException e) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse("Invalid email or password", "INVALID_CREDENTIALS"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Unexpected error occurred", "UNEXPECTED_ERROR"));
    }

    @ExceptionHandler(BulkheadFullException.class)
    public ResponseEntity<ErrorResponse> handleBulkheadFull(BulkheadFullException e) {
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)                    // 429
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(new ErrorResponse("Service is at capacity, please retry shortly", "ENDPOINT_BUSY"));
    }
}
