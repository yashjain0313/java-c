package com.company.ecommerce.auth.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * Auth response returned after login or registration.
 *
 * MERN equivalent:
 *   res.json({
 *     accessToken:  jwt.sign({ id: user._id }, secret, { expiresIn: '15m' }),
 *     refreshToken: jwt.sign({ id: user._id }, refreshSecret, { expiresIn: '7d' }),
 *     tokenType:    'Bearer',
 *     user: { id, email, role }
 *   });
 *
 * Access token: short-lived (15 min) — used for API calls
 * Refresh token: long-lived (7 days) — used ONLY to get new access token
 *
 * Client stores:
 *   accessToken  → in-memory (or httpOnly cookie — more secure)
 *   refreshToken → httpOnly cookie (NOT localStorage — XSS risk)
 */
@Data
@Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;     // always "Bearer"
    private String userId;
    private String email;
    private String role;
}
