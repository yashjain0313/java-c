package com.company.ecommerce.auth.service;

import com.company.ecommerce.auth.dto.request.LoginRequest;
import com.company.ecommerce.auth.dto.request.RegisterRequest;
import com.company.ecommerce.auth.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refreshToken(String refreshToken);
    void logout(String refreshToken);
}
