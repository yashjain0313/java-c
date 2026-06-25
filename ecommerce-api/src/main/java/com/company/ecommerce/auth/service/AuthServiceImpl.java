package com.company.ecommerce.auth.service;

import com.company.ecommerce.auth.dto.request.LoginRequest;
import com.company.ecommerce.auth.dto.request.RegisterRequest;
import com.company.ecommerce.auth.dto.response.AuthResponse;
import com.company.ecommerce.common.event.UserRegisteredEvent;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.repository.UserRepository;
import com.company.ecommerce.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  AUTH SERVICE — Login, Register, Token Management                 ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN equivalent: your auth middleware + auth routes combined
 *
 *   // Express version of what register() does:
 *   router.post('/register', async (req, res) => {
 *     const { username, email, password } = req.body;
 *     const exists = await User.findOne({ email });
 *     if (exists) return res.status(400).json({ error: 'Email taken' });
 *
 *     const hashed = await bcrypt.hash(password, 12);
 *     const user   = await User.create({ username, email, password: hashed });
 *
 *     const accessToken  = jwt.sign({ id: user._id }, JWT_SECRET, { expiresIn: '15m' });
 *     const refreshToken = jwt.sign({ id: user._id }, REFRESH_SECRET, { expiresIn: '7d' });
 *     res.status(201).json({ accessToken, refreshToken });
 *   });
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository         userRepository;
    private final PasswordEncoder         passwordEncoder;
    private final JwtService              jwtService;
    private final AuthenticationManager   authenticationManager;
    private final ApplicationEventPublisher eventPublisher;
    /*
     * ApplicationEventPublisher — Spring's internal event bus.
     * Injected automatically by Spring (it's a built-in bean).
     * Like: const emitter = require('./eventEmitter') in Node.js
     * But you don't create it — Spring gives it to you.
     */
    /*
     * AuthenticationManager — Spring Security's authentication orchestrator
     * It delegates to our DaoAuthenticationProvider (configured in SecurityConfig):
     *   1. Load user by email (UserDetailsServiceImpl)
     *   2. BCrypt compare password hash
     *   3. Check account status (active, not locked, etc.)
     *   4. Throw exception if any check fails
     *
     * This is the "verify credentials" step before issuing JWT.
     */

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Business rules
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken");
        }

        // Build and save user
        User user = User.builder()
            .username(request.getUsername())
            .email(request.getEmail().toLowerCase().trim())
            .password(passwordEncoder.encode(request.getPassword()))
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .role(User.Role.USER)
            .build();

        User saved = userRepository.save(user);
        log.info("New user registered: {}", saved.getEmail());

        // Publish domain event — listeners handle email, analytics, audit log
        // Fires AFTER transaction commits (@TransactionalEventListener on listeners)
        // Node.js: emitter.emit('user:registered', saved)
        eventPublisher.publishEvent(new UserRegisteredEvent(this, saved));

        // Issue tokens immediately after registration
        return buildAuthResponse(saved);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getEmail(),
                    request.getPassword()
                )
            );
            /*
             * UsernamePasswordAuthenticationToken = Spring Security's auth request.
             * Carries the credentials (email + password).
             *
             * authenticationManager.authenticate():
             *   → calls UserDetailsServiceImpl.loadUserByUsername(email)
             *   → BCrypt.matches(request.getPassword(), user.getPassword())
             *   → throws BadCredentialsException if any check fails
             *
             * Node.js equivalent:
             *   const user = await User.findOne({ email });
             *   if (!user) throw new Error('Invalid');
             *   const valid = await bcrypt.compare(password, user.password);
             *   if (!valid) throw new Error('Invalid');
             */
        } catch (BadCredentialsException e) {
            // SECURITY: NEVER reveal which credential was wrong!
            // "Invalid email" → attacker knows email doesn't exist → enumeration attack
            // "Invalid password" → attacker knows email is valid → targeted brute force
            // Always use a generic message:
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        String email;
        try {
            email = jwtService.extractSubject(refreshToken);
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (!jwtService.isTokenValid(refreshToken, user.getEmail())) {
            throw new BadCredentialsException("Refresh token expired or invalid");
        }

        // Issue new access token, return same refresh token
        // (In production: implement Refresh Token Rotation — issue new refresh token too)
        Map<String, Object> claims = buildClaims(user);
        String newAccessToken = jwtService.generateAccessToken(user.getEmail(), claims);

        return AuthResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(refreshToken)  // reuse — or rotate in production
            .tokenType("Bearer")
            .userId(user.getId())
            .email(user.getEmail())
            .role(user.getRole().name())
            .build();
    }

    @Override
    public void logout(String refreshToken) {
        /*
         * THE STATELESS JWT LOGOUT PROBLEM — important to understand:
         *
         * JWTs are self-contained and stateless. Once issued, you CANNOT
         * invalidate them server-side (unlike sessions stored in DB/Redis).
         *
         * Solutions:
         *
         * Option 1 (current — simple but not perfect):
         *   Client deletes tokens. Access token expires in 15 min naturally.
         *   Risk: if token is stolen, it works until expiry.
         *
         * Option 2 (production standard — Redis blocklist):
         *   Store revoked tokens in Redis with their remaining TTL:
         *   redis.setex("revoked:" + jti, remainingTtl, "true")
         *   On every request: check if token ID (jti) is in blocklist.
         *   Token is "logically" invalid even though it's cryptographically valid.
         *
         * Option 3 (Refresh Token Rotation — most secure):
         *   Each refresh stores ONE-TIME token in DB.
         *   On use: delete old, issue new.
         *   Stolen refresh token is detected immediately (replay attack).
         *
         * Phase 7 implements Option 2+3 with Redis.
         */
        log.info("Logout called — client should discard tokens. (Redis blocklist: Phase 7)");
    }

    // ─── PRIVATE HELPERS ──────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user) {
        Map<String, Object> claims = buildClaims(user);
        String accessToken  = jwtService.generateAccessToken(user.getEmail(), claims);
        String refreshToken = jwtService.generateRefreshToken(user.getEmail());

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .userId(user.getId())
            .email(user.getEmail())
            .role(user.getRole().name())
            .build();
    }

    private Map<String, Object> buildClaims(User user) {
        /*
         * Extra JWT claims — data embedded in the token payload.
         * Client can decode (NOT verify) to read role without extra API call.
         *
         * Node.js: jwt.sign({ id: user._id, role: user.role }, secret)
         *
         * WARNING: Don't put sensitive data in JWT — it's base64 encoded,
         * not encrypted. Anyone can decode the payload.
         * Never put: password, full PII, credit card info.
         */
        Map<String, Object> claims = new HashMap<>();
        claims.put("role",   user.getRole().name());
        claims.put("userId", user.getId());
        return claims;
    }
}
