package com.company.ecommerce.config;

import com.company.ecommerce.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  SECURITY CONFIG — The Guardian of Your API                       ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * This is the most important configuration class in the application.
 * It defines: who can access what, how auth works, CORS, sessions.
 *
 * MERN EQUIVALENT: Your combined security setup
 *
 *   // Express version of what this entire file configures:
 *   app.use(cors({ origin: 'https://yourapp.com', credentials: true }));
 *   app.use(helmet());                    // secure headers
 *   app.use(authenticateToken);           // JWT middleware
 *   app.use('/api/auth', publicRoutes);   // no auth needed
 *   app.use('/api', requireAuth);         // auth required
 *   app.use('/api/admin', requireAdmin);  // admin only
 *
 * Spring Security does ALL of this through configuration beans.
 *
 * ─────────────────────────────────────────────────────────────────────
 * @Configuration: this class defines Spring beans
 * @EnableWebSecurity: activates Spring Security for web layer
 * @EnableMethodSecurity: enables @PreAuthorize on controllers
 *   Without this, @PreAuthorize("hasRole('ADMIN')") does NOTHING.
 * ─────────────────────────────────────────────────────────────────────
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    // ─── PUBLIC ENDPOINTS (no auth required) ─────────────────────────
    private static final String[] PUBLIC_ENDPOINTS = {
        "/api/v1/auth/**",        // login, register, refresh token
        "/swagger-ui/**",          // API documentation
        "/swagger-ui.html",
        "/v3/api-docs/**",
        "/actuator/health",        // health check for load balancer / k8s liveness probe
        "/error"                   // Spring's default error endpoint
    };

    // ═══════════════════════════════════════════════════════════════════
    // SECURITY FILTER CHAIN — The Core Configuration
    // ═══════════════════════════════════════════════════════════════════

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            // ── Disable CSRF ─────────────────────────────────────────
            .csrf(AbstractHttpConfigurer::disable)
            /*
             * CSRF (Cross-Site Request Forgery) attacks target COOKIE-BASED auth.
             * Since we use JWT in Authorization header (not cookies), CSRF is not relevant.
             * JWT Bearer tokens cannot be automatically sent by cross-site requests.
             *
             * IF you store JWT in httpOnly cookies → RE-ENABLE CSRF with proper token!
             * Express: app.use(csrf()); then send CSRF token in response header.
             */

            // ── CORS ─────────────────────────────────────────────────
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // ── Authorization Rules ───────────────────────────────────
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                // permitAll() = no authentication required
                // Express: no middleware on these routes

                .requestMatchers(HttpMethod.POST, "/api/v1/users").permitAll()
                // Allow user registration without auth (POST /users = create account)

                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                // hasRole("ADMIN") checks for "ROLE_ADMIN" in authorities
                // Express: (req, res, next) => req.user.role === 'ADMIN' ? next() : res.403()

                .anyRequest().authenticated()
                // Everything else requires a valid JWT token
                // Express: app.use('/api', jwtMiddleware)
            )

            // ── Session Policy ────────────────────────────────────────
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            /*
             * STATELESS: Spring Security will NEVER create HttpSessions.
             * Every request must authenticate via JWT — no "remember me" session.
             *
             * WHY STATELESS?
             *   → Horizontal scaling: any server can handle any request
             *   → No session affinity (sticky sessions) needed in load balancer
             *   → Microservice-friendly: services don't share session stores
             *   → REST principle: server is stateless
             *
             * Node.js JWT apps are naturally stateless — same principle.
             */

            // ── Authentication Provider ───────────────────────────────
            .authenticationProvider(authenticationProvider())

            // ── Add JWT Filter ────────────────────────────────────────
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            /*
             * Our JwtAuthFilter runs BEFORE Spring's default form-login filter.
             * Order: JwtAuthFilter → UsernamePasswordAuthenticationFilter → Controller
             *
             * JwtAuthFilter:
             *   1. Extracts Bearer token from header
             *   2. Validates token
             *   3. Sets SecurityContext
             *
             * Then Spring's authorization check:
             *   Is this endpoint public? → Allow
             *   Is SecurityContext set?   → Allow
             *   Otherwise?                → 401 Unauthorized
             *
             * Express equivalent:
             *   app.use(jwtMiddleware);  // before routes
             *   app.use('/api', requireAuth);  // then check auth
             */

            .build();
    }

    // ═══════════════════════════════════════════════════════════════════
    // BEANS
    // ═══════════════════════════════════════════════════════════════════

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
        /*
         * BCrypt with work factor 12 (cost factor).
         * Work factor 12 ≈ 300ms per hash on modern hardware.
         * This makes brute-force attacks expensive (300ms × millions of attempts).
         *
         * Work factor guide:
         *   10: ~100ms (common default)
         *   12: ~300ms (recommended for production)
         *   14: ~1200ms (very high security, slower UX)
         *
         * Node.js: const hash = await bcrypt.hash(password, 12);
         * Java:    passwordEncoder.encode(password);
         *
         * @Bean = Spring manages this singleton.
         * Inject anywhere: private final PasswordEncoder passwordEncoder;
         */
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        // HOW to load the user: from DB via UserDetailsServiceImpl
        provider.setPasswordEncoder(passwordEncoder());
        // HOW to verify password: BCrypt comparison
        return provider;
        /*
         * DaoAuthenticationProvider = database-backed authentication.
         * When login() calls authenticationManager.authenticate(token):
         *   1. provider.loadUserByUsername(email) → User from DB
         *   2. BCrypt.matches(rawPassword, hashedPassword) → true/false
         *   3. User.isAccountNonLocked() → is user active?
         *   4. Throws BadCredentialsException if step 2 or 3 fails
         *
         * Express equivalent:
         *   const user = await User.findOne({ email });
         *   const valid = await bcrypt.compare(password, user.password);
         *   if (!valid) throw new Error('Bad credentials');
         */
    }

    @Bean
    public AuthenticationManager authenticationManager(
        AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
        /*
         * AuthenticationManager is the entry point for all authentication.
         * Injected into AuthServiceImpl.login() to verify credentials.
         * Spring wires this automatically — we just expose it as a bean.
         */
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOriginPatterns(List.of(
            "http://localhost:3000",     // React dev (Create React App)
            "http://localhost:5173",     // Vite dev
            "http://localhost:4200",     // Angular dev
            "https://*.yourcompany.com"  // Production (subdomain wildcard)
        ));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(
            "Authorization", "Content-Type", "Accept", "X-Requested-With"
        ));
        config.setExposedHeaders(List.of("X-Total-Count"));  // for pagination headers
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);  // cache preflight result for 1 hour
        /*
         * maxAge 3600: browser won't send OPTIONS preflight for 1 hour after first success.
         * Reduces unnecessary OPTIONS requests for frequent API calls.
         *
         * Express equivalent:
         *   app.use(cors({
         *     origin: ['http://localhost:3000'],
         *     methods: ['GET','POST','PUT','DELETE','PATCH'],
         *     allowedHeaders: ['Authorization','Content-Type'],
         *     credentials: true,
         *     maxAge: 3600
         *   }));
         */

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
