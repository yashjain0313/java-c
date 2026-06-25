package com.company.ecommerce.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  API RESPONSE WRAPPER — Consistent Response Envelope             ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Every API response follows this structure:
 * {
 *   "success":   true,
 *   "message":   "User created successfully",
 *   "data":      { ...actual data... },
 *   "timestamp": "2024-01-01T12:00:00Z"
 * }
 *
 * MERN equivalent: your response utility function
 *
 *   // Node.js:
 *   const sendSuccess = (res, data, message, status = 200) => {
 *     res.status(status).json({
 *       success: true, message, data, timestamp: new Date().toISOString()
 *     });
 *   };
 *   const sendError = (res, message, status) => {
 *     res.status(status).json({
 *       success: false, message, timestamp: new Date().toISOString()
 *     });
 *   };
 *
 * WHY a wrapper?
 *   1. Consistent format — frontend knows exactly what to expect
 *   2. success flag — easy to check response status
 *   3. timestamp — built-in for debugging
 *   4. Centralized — change format in one place
 *
 * ─────────────────────────────────────────────────────────────────────
 * GENERICS: ApiResponse<T>
 *   T = any type:
 *     ApiResponse<UserResponse>      → response.data is UserResponse
 *     ApiResponse<List<UserResponse>> → response.data is a list
 *     ApiResponse<PageResponse<UserResponse>> → paginated
 *     ApiResponse<Map<String, String>>  → validation errors
 *
 * TypeScript equivalent: interface ApiResponse<T> { data: T; ... }
 * ─────────────────────────────────────────────────────────────────────
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
/*
 * @JsonInclude(NON_NULL): Omit null fields from JSON output.
 * If message is null → it won't appear in the JSON at all.
 * Clean, minimal responses.
 *
 * Node.js: JSON.stringify removes undefined but not null.
 * You'd need: const clean = Object.fromEntries(
 *   Object.entries(obj).filter(([_, v]) => v != null)
 * );
 */
public class ApiResponse<T> {

    private final boolean success;
    private final String message;
    private final T data;
    private final Instant timestamp;

    // ─── FACTORY METHODS ──────────────────────────────────────────────
    // Static factory methods are preferred over constructors for clarity.
    // ApiResponse.success(data) vs new ApiResponse(true, null, data, now())

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
            .success(true)
            .data(data)
            .timestamp(Instant.now())
            .build();
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
            .success(true)
            .message(message)
            .data(data)
            .timestamp(Instant.now())
            .build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
            .success(false)
            .message(message)
            .timestamp(Instant.now())
            .build();
    }
}
