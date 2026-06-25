package com.company.ecommerce.common.exception;

import com.company.ecommerce.common.response.ApiResponse;
import com.company.ecommerce.domain.product.exception.ProductNotFoundException;
import com.company.ecommerce.domain.user.exception.UserNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  GLOBAL EXCEPTION HANDLER — Centralized Error Handling            ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Catches ALL exceptions from ALL controllers in ONE place.
 * Without this: Spring returns ugly XML/HTML error pages with stack traces.
 * With this: Clean JSON in our ApiResponse format every time.
 *
 * MERN EQUIVALENT: Your Express error-handling middleware
 *
 *   // Express — must be LAST middleware, must have 4 params:
 *   app.use((err, req, res, next) => {
 *     if (err.name === 'ValidationError') {
 *       return res.status(400).json({ success: false, error: err.message });
 *     }
 *     if (err.name === 'NotFoundError') {
 *       return res.status(404).json({ success: false, error: err.message });
 *     }
 *     console.error(err);
 *     res.status(500).json({ success: false, error: 'Internal server error' });
 *   });
 *
 * Spring version:
 *   @RestControllerAdvice = AOP-based — intercepts exceptions from
 *   ANY @RestController across the entire application.
 *   Order of @ExceptionHandler methods matters — more specific first.
 *
 * ─────────────────────────────────────────────────────────────────────
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody
 * @ControllerAdvice: applies to all controllers (cross-cutting concern)
 * @ResponseBody: serialize return value to JSON
 *
 * The exception handling flow:
 *   1. Controller method throws exception
 *   2. Spring unwinds the call stack
 *   3. Finds matching @ExceptionHandler here
 *   4. Calls the handler method
 *   5. Returns the ResponseEntity as HTTP response
 *   6. NO exception reaches the client — clean JSON instead
 * ─────────────────────────────────────────────────────────────────────
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ═══════════════════════════════════════════════════════════════════
    // 404 — NOT FOUND
    // ═══════════════════════════════════════════════════════════════════

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleUserNotFound(UserNotFoundException ex) {
        log.warn("User not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleProductNotFound(ProductNotFoundException ex) {
        log.warn("Product not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ApiResponse.error(ex.getMessage()));
    }

    // ═══════════════════════════════════════════════════════════════════
    // 400 — BAD REQUEST (Validation)
    // ═══════════════════════════════════════════════════════════════════

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationErrors(
        MethodArgumentNotValidException ex
    ) {
        /*
         * Thrown when @Valid fails on a DTO.
         *
         * IMPORTANT: collects ALL field errors at once — not just the first one.
         * Client gets: { "email": "Invalid email", "password": "Too short" }
         * Instead of: "Validation failed" (which forces client to fix one, submit, get next)
         *
         * Express/Joi equivalent:
         *   const { error } = schema.validate(body, { abortEarly: false });
         *   // abortEarly: false = collect all errors
         *   const messages = error.details.reduce((acc, e) => {
         *     acc[e.path[0]] = e.message;
         *     return acc;
         *   }, {});
         *   res.status(400).json({ errors: messages });
         */
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult()
            .getAllErrors()
            .forEach(error -> {
                String field = ((FieldError) error).getField();
                String message = error.getDefaultMessage();
                fieldErrors.put(field, message);
            });

        log.warn("Validation failed: {}", fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse.<Map<String, String>>builder()
                .success(false)
                .message("Validation failed")
                .data(fieldErrors)
                .build()
            );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Bad request: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
        MethodArgumentTypeMismatchException ex
    ) {
        // e.g., passing "abc" for a UUID path variable
        String message = "Invalid value '%s' for parameter '%s'"
            .formatted(ex.getValue(), ex.getName());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse.error(message));
        /*
         * Java 15+ Text Blocks + formatted() = String.format() modern version.
         * JS equivalent: `Invalid value '${value}' for parameter '${name}'`
         */
    }

    // ═══════════════════════════════════════════════════════════════════
    // 401 — UNAUTHORIZED
    // ═══════════════════════════════════════════════════════════════════

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        // SECURITY: Always use generic message — never reveal why auth failed
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse.error("Invalid credentials"));
    }

    // ═══════════════════════════════════════════════════════════════════
    // 403 — FORBIDDEN
    // ═══════════════════════════════════════════════════════════════════

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        // @PreAuthorize check failed
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(ApiResponse.error("Access denied: insufficient permissions"));
    }

    // ═══════════════════════════════════════════════════════════════════
    // 500 — INTERNAL SERVER ERROR (catch-all)
    // ═══════════════════════════════════════════════════════════════════

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex) {
        /*
         * Catch-all: handles any unhandled exception.
         *
         * TWO CRITICAL RULES:
         * 1. LOG the full error internally (with stack trace)
         * 2. Return VAGUE message to client (never expose internals)
         *
         * Express equivalent:
         *   app.use((err, req, res, next) => {
         *     console.error(err.stack);   // log internally
         *     res.status(500).json({ error: 'Internal server error' }); // vague
         *   });
         *
         * NEVER return: ex.getMessage() to the client!
         * It might contain: SQL queries, class names, file paths, config values.
         * All of that is valuable to an attacker.
         */
        log.error("Unhandled exception on {} {}: {}",
            "REQUEST", ex.getClass().getSimpleName(), ex.getMessage(), ex);
        // The final `ex` argument → Slf4j logs the full stack trace

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.error("An unexpected error occurred. Please try again later."));
    }
}
