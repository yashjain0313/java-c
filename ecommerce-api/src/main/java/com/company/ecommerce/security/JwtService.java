package com.company.ecommerce.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  JWT SERVICE — Token Generation & Validation                      ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: your utils/jwt.utils.js
 *
 *   const jwt = require('jsonwebtoken');
 *
 *   exports.generateToken = (user) =>
 *     jwt.sign({ id: user._id, role: user.role },
 *              process.env.JWT_SECRET,
 *              { expiresIn: '15m' });
 *
 *   exports.verifyToken = (token) =>
 *     jwt.verify(token, process.env.JWT_SECRET);
 *
 * Same concepts, different library (jjwt for Java).
 *
 * ─────────────────────────────────────────────────────────────────────
 * JWT Structure (same in every language):
 *
 *   HEADER.PAYLOAD.SIGNATURE
 *
 *   Header:    { "alg": "HS256", "typ": "JWT" }
 *   Payload:   { "sub": "user@email.com", "role": "USER", "iat": 1234, "exp": 5678 }
 *   Signature: HMAC_SHA256(base64(header) + "." + base64(payload), secret)
 *
 * The secret key must be:
 *   → At least 256 bits (32 bytes) for HS256
 *   → Stored in environment variables (never hardcoded!)
 *   → Generated with: openssl rand -base64 64
 * ─────────────────────────────────────────────────────────────────────
 */
@Service
@Slf4j
public class JwtService {

    @Value("${app.security.jwt.secret}")
    private String jwtSecret;
    /*
     * @Value("${...}") = inject value from application.yml
     * Node.js equivalent: process.env.JWT_SECRET
     *
     * The value can be:
     *   - Hardcoded in application.yml (dev only!)
     *   - ${JWT_SECRET} = from environment variable (production)
     *   - ${JWT_SECRET:default} = env var with fallback
     */

    @Value("${app.security.jwt.expiration-ms}")
    private long jwtExpirationMs;         // 900000 = 15 minutes

    @Value("${app.security.jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;     // 604800000 = 7 days

    // ─── KEY MANAGEMENT ───────────────────────────────────────────────

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
        /*
         * Creates HMAC-SHA256 key from base64-encoded secret string.
         * The SecretKey object is used for both signing and verification.
         *
         * Node.js: Buffer.from(process.env.JWT_SECRET, 'base64')
         * But jjwt does this conversion and wraps it in a proper Key object.
         *
         * SECURITY: In production, consider:
         *   - RSA asymmetric keys (RS256): private key signs, public key verifies
         *   - This allows API gateway to verify tokens without the signing secret
         *   - HMAC (HS256) is fine for single-service architectures
         */
    }

    // ─── TOKEN GENERATION ─────────────────────────────────────────────

    public String generateAccessToken(String subject, Map<String, Object> extraClaims) {
        return Jwts.builder()
            .claims(extraClaims)
            .subject(subject)                                    // "sub" claim = email
            .issuedAt(new Date())                                // "iat" claim
            .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))  // "exp" claim
            .signWith(getSigningKey())
            .compact();                                          // build the JWT string
        /*
         * Node.js equivalent:
         *   jwt.sign(
         *     { ...extraClaims, sub: subject },
         *     secret,
         *     { expiresIn: '15m', algorithm: 'HS256' }
         *   )
         *
         * Output: "eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoiVVNFUiIsInN1YiI6InVzZXJAZW..." (JWT string)
         */
    }

    public String generateAccessToken(String subject) {
        return generateAccessToken(subject, new HashMap<>());
        /*
         * Method OVERLOADING — same method name, different parameters.
         * Java resolves which one to call at compile time based on argument types.
         * Node.js doesn't have overloading — you'd use default params:
         *   function generateToken(subject, claims = {}) { ... }
         */
    }

    public String generateRefreshToken(String subject) {
        return Jwts.builder()
            .subject(subject)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + refreshExpirationMs))
            .signWith(getSigningKey())
            .compact();
        // Refresh token: longer expiry, no extra claims (minimal payload)
    }

    // ─── CLAIM EXTRACTION ─────────────────────────────────────────────

    public String extractSubject(String token) {
        return extractClaim(token, Claims::getSubject);
        /*
         * Method reference: Claims::getSubject = claims -> claims.getSubject()
         * Java's version of arrow functions, but for existing methods.
         * Node.js: jwt.decode(token).sub
         */
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        /*
         * GENERICS + FUNCTIONAL INTERFACE:
         *
         * <T> = type parameter (like TypeScript generics)
         * Function<Claims, T> = a function that takes Claims and returns T
         *
         * This is a higher-order function — like passing callbacks in Node.js:
         *   const getClaim = (token, extractor) => {
         *     const claims = decodeToken(token);
         *     return extractor(claims);
         *   }
         *
         * Usage:
         *   String email = extractClaim(token, Claims::getSubject);  // T = String
         *   Date   expiry = extractClaim(token, Claims::getExpiration); // T = Date
         */
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
            /*
             * This does:
             * 1. Parse the JWT string (split by ".")
             * 2. Verify the signature (HMAC-SHA256)
             * 3. Check expiration
             * 4. Return the payload (claims)
             *
             * Node.js: jwt.verify(token, secret)
             * Both throw exceptions if invalid or expired.
             */
        } catch (ExpiredJwtException e) {
            log.warn("JWT expired: {}", e.getMessage());
            throw e;
        } catch (JwtException e) {
            log.warn("Invalid JWT: {}", e.getMessage());
            throw e;
        }
    }

    // ─── VALIDATION ───────────────────────────────────────────────────

    public boolean isTokenValid(String token, String expectedSubject) {
        try {
            String subject = extractSubject(token);
            return subject.equals(expectedSubject) && !isTokenExpired(token);
        } catch (JwtException e) {
            return false;
        }
        /*
         * Validation checks:
         *   1. Subject matches (token is for this user)
         *   2. Not expired
         *   3. Signature valid (caught by extractAllClaims if invalid)
         *
         * Node.js: try { jwt.verify(token, secret); return true; } catch { return false; }
         */
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }
}
