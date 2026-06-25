package com.company.ecommerce.domain.user.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  DTO (Data Transfer Object) — API Input Contract                  ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Joi/Zod schema for request body validation
 *
 *   // Joi equivalent:
 *   const createUserSchema = Joi.object({
 *     username: Joi.string().alphanum().min(3).max(50).required(),
 *     email:    Joi.string().email().max(100).required(),
 *     password: Joi.string().min(8).max(100)
 *                  .pattern(/(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])/).required(),
 *     firstName: Joi.string().max(50).required(),
 *     lastName:  Joi.string().max(50)
 *   });
 *
 *   // NestJS class-validator equivalent (VERY similar to Spring):
 *   class CreateUserDto {
 *     @IsString() @Length(3, 50) username: string;
 *     @IsEmail() email: string;
 *     @MinLength(8) @Matches(/.../) password: string;
 *   }
 *
 * ─────────────────────────────────────────────────────────────────────
 * @Data (Lombok) = @Getter + @Setter + @ToString + @EqualsAndHashCode
 * Generates all boilerplate for a simple data-holding class.
 *
 * WHY SEPARATE DTOs FROM ENTITIES?
 *
 * 1. SECURITY (most important):
 *    Entity has: id, role, isActive, createdAt, password...
 *    If you accept Entity directly as request body, malicious client sends:
 *      { "username": "hacker", "role": "ADMIN", "active": true }
 *    → You'd accidentally save an admin user!
 *
 *    DTO only has: username, email, password, firstName, lastName
 *    Role? Not in DTO. Attackers can't set it. Period.
 *
 * 2. VALIDATION AT BOUNDARY:
 *    Validate at the API boundary, not deep in service/entity layers.
 *    If validation fails → 400 immediately, never reaches service.
 *
 * 3. API STABILITY:
 *    DB schema changes don't break API (and vice versa).
 *    Add internal fields to entity? DTO doesn't change → no breaking change.
 *
 * 4. VERSIONING:
 *    /api/v1 uses CreateUserRequestV1
 *    /api/v2 uses CreateUserRequestV2 (different fields)
 *    Same entity underneath.
 * ─────────────────────────────────────────────────────────────────────
 */
@Data
public class CreateUserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_]+$",
        message = "Username can only contain letters, numbers, and underscores"
    )
    private String username;
    /*
     * @NotBlank = not null AND not empty string AND not only whitespace
     * @Size     = length constraint
     * @Pattern  = regex validation
     *
     * Error message appears in: { "data": { "username": "Username is required" } }
     * All validation errors collected at once — client gets ALL problems, not just first.
     */

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")
    @Size(max = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be 8-100 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
        message = "Password must contain uppercase, lowercase, digit, and special character (@$!%*?&)"
    )
    private String password;
    /*
     * Strong password validation via regex.
     * Positive lookaheads:
     *   (?=.*[a-z])  → at least one lowercase
     *   (?=.*[A-Z])  → at least one uppercase
     *   (?=.*\\d)    → at least one digit (\\d = \d in regex, double backslash in Java string)
     *   (?=.*[@...]) → at least one special character
     */

    @NotBlank(message = "First name is required")
    @Size(max = 50)
    private String firstName;

    @Size(max = 50)
    private String lastName;
    // @Size without @NotBlank = optional field (can be null) with max length
}
