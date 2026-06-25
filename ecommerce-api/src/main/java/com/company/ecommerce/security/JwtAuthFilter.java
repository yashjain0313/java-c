package com.company.ecommerce.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  JWT AUTH FILTER — The Security Middleware                        ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Runs on EVERY incoming HTTP request, BEFORE it hits your controller.
 * Extracts JWT → validates → loads user → sets security context.
 *
 * MERN EQUIVALENT: Your Express JWT middleware
 *
 *   // Express version:
 *   const authenticateToken = async (req, res, next) => {
 *     const authHeader = req.headers['authorization'];
 *     const token = authHeader?.split(' ')[1]; // "Bearer <token>"
 *
 *     if (!token) return next(); // no token → pass through (public routes)
 *
 *     try {
 *       const payload = jwt.verify(token, process.env.JWT_SECRET);
 *       req.user = await User.findById(payload.id); // attach user to request
 *       next();
 *     } catch (err) {
 *       return res.status(401).json({ error: 'Invalid token' });
 *     }
 *   };
 *   app.use(authenticateToken);
 *
 * Spring version does the EXACT same thing but:
 * 1. "req.user" = SecurityContextHolder.getContext().getAuthentication()
 * 2. Filter runs via Spring's filter chain (not Express middleware chain)
 * 3. Return 401 is handled by Spring Security's entry point
 *
 * ─────────────────────────────────────────────────────────────────────
 * OncePerRequestFilter = guaranteed to run EXACTLY ONCE per request.
 * Some filter implementations can run multiple times in forward/include
 * chains. This class prevents that.
 * ─────────────────────────────────────────────────────────────────────
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain       // like Express's next()
    ) throws ServletException, IOException {

        // ── STEP 1: Extract token from Authorization header ──────────
        final String authHeader = request.getHeader("Authorization");
        /*
         * Express: req.headers['authorization']
         * Expected format: "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOi..."
         *                   ↑ prefix  ↑ JWT token
         */

        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);  // no token → pass through
            return;
            /*
             * If no Bearer token, just pass the request along.
             * Public routes (/auth/login, /auth/register) don't need tokens.
             * Spring Security's authorization rules will decide if access is allowed.
             * If protected route with no token → Spring returns 401 automatically.
             */
        }

        final String jwt = authHeader.substring(7);  // remove "Bearer " prefix (7 chars)

        // ── STEP 2: Extract user identifier from token ───────────────
        final String userEmail;
        try {
            userEmail = jwtService.extractSubject(jwt);
        } catch (Exception e) {
            log.warn("Failed to extract JWT subject from request to {}: {}",
                request.getRequestURI(), e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        // ── STEP 3: Validate and set authentication ──────────────────
        if (userEmail != null &&
            SecurityContextHolder.getContext().getAuthentication() == null) {
            /*
             * getAuthentication() == null = not yet authenticated for this request.
             * We check this to avoid redundant processing.
             *
             * SecurityContextHolder is THREAD-LOCAL — each request/thread gets
             * its own security context. It's automatically cleared at end of request.
             */

            // ── STEP 4: Load user from database ──────────────────────
            UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);
            /*
             * This hits the database: SELECT * FROM users WHERE email = ?
             * Called on every authenticated request.
             *
             * PERFORMANCE OPTIMIZATION (production):
             * Cache the UserDetails in Redis with key "userdetails::{email}"
             * TTL: 5 minutes. Reduces DB hits for high-traffic APIs.
             *
             * Express: const user = await User.findOne({ email: payload.sub });
             * Same concept — load user to attach to request context.
             */

            // ── STEP 5: Validate token ────────────────────────────────
            if (jwtService.isTokenValid(jwt, userDetails.getUsername())) {

                // ── STEP 6: Create Spring Security authentication object ──
                UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                        userDetails,              // principal (the User object)
                        null,                     // credentials (null = already authenticated)
                        userDetails.getAuthorities()  // [ROLE_USER] or [ROLE_ADMIN]
                    );
                authToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
                    // Adds IP address and session ID to auth details
                );

                // ── STEP 7: Set in SecurityContext ────────────────────
                SecurityContextHolder.getContext().setAuthentication(authToken);
                /*
                 * This is the equivalent of: req.user = userDetails; in Express
                 *
                 * After this point, in any controller:
                 *   SecurityContextHolder.getContext().getAuthentication().getPrincipal()
                 *   → returns the User object
                 *
                 * Or more elegantly in controllers:
                 *   @AuthenticationPrincipal User currentUser
                 *   → Spring injects the logged-in user automatically
                 *
                 * Express: req.user is set, accessible in all subsequent middleware/routes
                 */

                log.debug("Authenticated {} for {} {}",
                    userEmail, request.getMethod(), request.getRequestURI());
            }
        }

        // ── STEP 8: Continue to next filter / controller ─────────────
        filterChain.doFilter(request, response);  // Express: next()
    }
}
