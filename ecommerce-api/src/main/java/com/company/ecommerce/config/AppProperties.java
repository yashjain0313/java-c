package com.company.ecommerce.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  @ConfigurationProperties — Type-Safe Configuration               ║
 * ║  This is how senior engineers read config. Not @Value.            ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * TWO WAYS to read config in Spring:
 *
 * WAY 1 — @Value (the naive way):
 *   @Value("${app.security.jwt.secret}")
 *   private String jwtSecret;
 *
 *   Problems:
 *   → String literals spread across 20 files — typo = runtime crash
 *   → No type safety (everything is String until you parse it)
 *   → No validation — wrong value discovered at runtime
 *   → Hard to test — can't inject config objects easily
 *   → No IDE autocomplete
 *
 * WAY 2 — @ConfigurationProperties (the correct way):
 *   Binds the ENTIRE config subtree to a TYPED Java class.
 *   → IDE autocomplete works (IntelliJ shows all properties)
 *   → Type-safe: Duration, Integer, Boolean — not String
 *   → @Validated — crashes at STARTUP if config is wrong (fail-fast)
 *   → Mockable in tests: just create AppProperties object with test values
 *   → All config in ONE place — easy to find, easy to refactor
 *
 * ─────────────────────────────────────────────────────────────────────
 * MERN EQUIVALENT: A typed config object (like using TypeScript + zod for env vars)
 *
 *   // Node.js with zod (closest equivalent):
 *   import { z } from 'zod';
 *
 *   const configSchema = z.object({
 *     jwt: z.object({
 *       secret:      z.string().min(32),
 *       expiryMs:    z.number().default(900000),
 *     }),
 *     cors: z.object({
 *       allowedOrigins: z.array(z.string()).default(['http://localhost:3000'])
 *     })
 *   });
 *
 *   export const config = configSchema.parse({
 *     jwt: {
 *       secret:   process.env.JWT_SECRET,
 *       expiryMs: Number(process.env.JWT_EXPIRY_MS) || 900000
 *     }
 *   });
 *   // Runtime validation — crashes on startup if wrong. Same as Spring's @Validated.
 *
 * ─────────────────────────────────────────────────────────────────────
 * HOW BINDING WORKS:
 *
 *   application.yml:              Java class:
 *   ──────────────               ──────────────────────
 *   app:                         @Component
 *     security:                  @ConfigurationProperties("app")
 *       jwt:                     class AppProperties {
 *         secret: abc123           Security security;
 *         expiry-ms: 900000        class Security {
 *                                    Jwt jwt;
 *                                    class Jwt {
 *                                      String secret;
 *   expiry-ms → expiryMs (kebab-case → camelCase auto-conversion!)
 *                                    }
 *   This mapping is AUTOMATIC.  }
 *
 * ─────────────────────────────────────────────────────────────────────
 */
@Component
@ConfigurationProperties(prefix = "app")
// "app" = the top-level key in application.yml
// Everything under "app:" in YAML gets bound to this class
@Validated
// @Validated: run JSR-380 validations on the fields.
// If @NotBlank fails → APPLICATION FAILS TO START with a clear error:
// "Property 'app.security.jwt.secret' must not be blank"
// Much better than a NullPointerException at runtime 30 minutes later.
@Getter
@Setter
public class AppProperties {

    @NotNull
    private Security security = new Security();

    @NotNull
    private Cors cors = new Cors();

    // ─── Nested class: app.security ──────────────────────────────────
    @Getter
    @Setter
    public static class Security {
        // "static" nested class: doesn't need AppProperties instance to exist.
        // Non-static inner class: needs outer class instance → problematic for Spring binding.
        // ALWAYS use static nested classes for @ConfigurationProperties.

        @NotNull
        private Jwt jwt = new Jwt();

        @Getter
        @Setter
        public static class Jwt {
            @NotBlank(message = "JWT secret must not be blank")
            private String secret;

            @Min(value = 60000, message = "JWT expiry must be at least 1 minute")
            private long expirationMs = 900_000L;       // default: 15 min
            // 900_000 — Java allows underscores in numbers for readability. Like JS: 900_000

            @Min(value = 3600000, message = "Refresh expiry must be at least 1 hour")
            private long refreshExpirationMs = 604_800_000L; // default: 7 days
        }
    }

    // ─── Nested class: app.cors ──────────────────────────────────────
    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:3000,http://localhost:5173";
        // Comma-separated string — split in SecurityConfig when building CorsConfig

        public String[] getAllowedOriginsArray() {
            return allowedOrigins.split(",");
        }
    }
}
