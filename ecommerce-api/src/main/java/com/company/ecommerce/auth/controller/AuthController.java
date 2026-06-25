package com.company.ecommerce.auth.controller;

import com.company.ecommerce.auth.dto.request.LoginRequest;
import com.company.ecommerce.auth.dto.request.RegisterRequest;
import com.company.ecommerce.auth.dto.response.AuthResponse;
import com.company.ecommerce.auth.service.AuthService;
import com.company.ecommerce.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication endpoints — ALL public (no JWT required).
 * Registered in SecurityConfig as permitAll().
 *
 * MERN equivalent: your authRoutes.js (login/register routes with no middleware)
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Login, register, and token management")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user account")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        log.info("POST /auth/register → {}", request.getEmail());
        return ApiResponse.success("Registration successful", authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Login and receive JWT tokens")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("POST /auth/login → {}", request.getEmail());
        return ApiResponse.success("Login successful", authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Get new access token using refresh token")
    public ApiResponse<AuthResponse> refreshToken(
        @RequestParam String refreshToken
    ) {
        return ApiResponse.success(authService.refreshToken(refreshToken));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Logout (invalidate refresh token)")
    public void logout(@RequestParam String refreshToken) {
        authService.logout(refreshToken);
    }
}
