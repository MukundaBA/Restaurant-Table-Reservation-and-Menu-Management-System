package com.bmsce.restaurantreservation.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalidBody(MethodArgumentNotValidException ex,
                                                           HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return validationError(request, "Request validation failed", fields);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> invalidParameters(HandlerMethodValidationException ex,
                                                                 HttpServletRequest request) {
        if (ex.isForReturnValue()) {
            return serverError(request);
        }
        Map<String, String> fields = new LinkedHashMap<>();
        for (var result : ex.getParameterValidationResults()) {
            for (var error : result.getResolvableErrors()) {
                String name = error instanceof FieldError fieldError ? fieldError.getField()
                        : result.getMethodParameter().getParameterName();
                fields.putIfAbsent(name, error.getDefaultMessage());
            }
        }
        return validationError(request, "Request validation failed", fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> constraintViolation(ConstraintViolationException ex,
                                                                   HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (var violation : ex.getConstraintViolations()) {
            String path = violation.getPropertyPath().toString();
            fields.putIfAbsent(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
        }
        return validationError(request, "Request validation failed", fields);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Map<String, Object>> invalidRequest(InvalidRequestException ex, HttpServletRequest request) {
        return validationError(request, ex.getMessage(), Map.of(ex.getField(), ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParameter(MissingServletRequestParameterException ex,
                                                                HttpServletRequest request) {
        String name = ex.getParameterName();
        return validationError(request, "Missing required parameter " + name, Map.of(name, "Value is required"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> invalidType(MethodArgumentTypeMismatchException ex,
                                                           HttpServletRequest request) {
        return validationError(request, "Invalid value for " + ex.getName(), Map.of(ex.getName(), "Invalid format"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadableBody(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "Missing or malformed JSON request body");
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<Map<String, Object>> conflict(ResourceConflictException ex, HttpServletRequest request) {
        return error(request, HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> dataConflict(HttpServletRequest request) {
        return error(request, HttpStatus.CONFLICT, "The request conflicts with an existing record");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception ex, HttpServletRequest request) {
        // Preserve Spring MVC client errors and headers such as Allow on a 405.
        if (ex instanceof ErrorResponse response && response.getStatusCode().is4xxClientError()) {
            HttpStatus status = HttpStatus.valueOf(response.getStatusCode().value());
            return error(request, status, status.getReasonPhrase(), response.getHeaders(), Map.of());
        }
        return serverError(request);
    }

    private ResponseEntity<Map<String, Object>> serverError(HttpServletRequest request) {
        return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    private ResponseEntity<Map<String, Object>> validationError(HttpServletRequest request, String message,
                                                               Map<String, String> fields) {
        return error(request, HttpStatus.BAD_REQUEST, message, HttpHeaders.EMPTY, fields);
    }

    private ResponseEntity<Map<String, Object>> error(HttpServletRequest request, HttpStatus status, String message) {
        return error(request, status, message, HttpHeaders.EMPTY, Map.of());
    }

    private ResponseEntity<Map<String, Object>> error(HttpServletRequest request, HttpStatus status, String message,
                                                     HttpHeaders headers, Map<String, String> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", request.getRequestURI());
        if (!fields.isEmpty()) {
            body.put("validationErrors", fields);
        }
        return ResponseEntity.status(status).headers(headers).body(body);
    }
}
