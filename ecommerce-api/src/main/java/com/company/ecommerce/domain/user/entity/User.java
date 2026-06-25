package com.company.ecommerce.domain.user.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  JPA ENTITY — The Database Model                                  ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Mongoose Schema + Model combined
 *
 *   // Mongoose:
 *   const userSchema = new mongoose.Schema({
 *     username:  { type: String, required: true, unique: true, maxlength: 50 },
 *     email:     { type: String, required: true, unique: true },
 *     password:  { type: String, required: true },
 *     role:      { type: String, enum: ['USER','ADMIN'], default: 'USER' },
 *     isActive:  { type: Boolean, default: true }
 *   }, { timestamps: true });
 *   const User = mongoose.model('User', userSchema);
 *
 * KEY DIFFERENCE: Java Entity is a CLASS.
 * The @Entity annotation tells Hibernate (ORM) to MAP this class
 * to a database table automatically.
 *
 * Hibernate handles:
 *   - Generating DDL (CREATE TABLE) from your class
 *   - SELECT query → Java object (deserialization)
 *   - Java object → INSERT/UPDATE SQL (serialization)
 *
 * ─────────────────────────────────────────────────────────────────────
 * LOMBOK ANNOTATIONS — the boilerplate killer:
 *
 * @Getter          → generates getUsername(), getEmail(), etc.
 * @Setter          → generates setUsername(), setEmail(), etc.
 * @NoArgsConstructor  → generates User() empty constructor
 * @AllArgsConstructor → generates User(id, username, ...) constructor
 * @Builder         → enables User.builder().username("john").email("j@j.com").build()
 * @ToString        → generates toString() — useful for logging
 * @EqualsAndHashCode → generates equals() and hashCode()
 *
 * Without Lombok, a 10-field class = 150+ lines of boilerplate.
 * With Lombok, it's just these annotations.
 * ─────────────────────────────────────────────────────────────────────
 */
@Entity
@Table(
    name = "users",
    indexes = {
        // Database indexes — critical for query performance
        // Mongoose equivalent: userSchema.index({ email: 1 }, { unique: true })
        @Index(name = "idx_users_email",    columnList = "email",    unique = true),
        @Index(name = "idx_users_username", columnList = "username", unique = true)
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "password")  // SECURITY: NEVER include password in toString() / logs
public class User implements UserDetails {

    /*
     * implements UserDetails — WHY?
     *
     * This is a Spring Security INTERFACE. By implementing it, you tell Spring:
     * "This class CAN be used as a security principal (authenticated user)"
     *
     * Spring Security then knows how to:
     *   1. Load this user by identifier (email/username)
     *   2. Check account status (locked? expired? disabled?)
     *   3. Get user's permissions (roles)
     *
     * Express/Passport.js equivalent:
     *   passport.use(new JwtStrategy(opts, (payload, done) => {
     *     User.findById(payload.id).then(user => done(null, user));
     *   }));
     *   // The user object returned is attached to req.user
     *
     * Spring's version is more structured — you DEFINE the contract via interface.
     */

    // ─── PRIMARY KEY ──────────────────────────────────────────────────

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    /*
     * @Id          = this is the primary key (every entity MUST have one)
     * @GeneratedValue = auto-generate the ID value
     *
     * GenerationType.UUID → "550e8400-e29b-41d4-a716-446655440000"
     * GenerationType.IDENTITY → auto-increment integer (1, 2, 3...)
     * GenerationType.SEQUENCE → database sequence object
     *
     * WHY UUID in production?
     *   → No ID enumeration attack (attacker can't guess /users/1, /users/2)
     *   → Safe for distributed systems (no collision when merging DBs)
     *   → MongoDB uses ObjectId for the same reasons
     *
     * MongoDB: _id is auto-generated ObjectId (similar concept)
     */
    @Column(name = "id")
    private String id;

    // ─── FIELDS ───────────────────────────────────────────────────────

    @Column(nullable = false, unique = true, length = 50)
    /*
     * Column constraints map to SQL DDL:
     *   nullable = false  → NOT NULL
     *   unique = true     → UNIQUE constraint (enforced at DB level)
     *   length = 50       → VARCHAR(50)
     *
     * Mongoose: { type: String, required: true, unique: true, maxlength: 50 }
     *
     * IMPORTANT: @Column constraints define DB schema.
     * Use @NotBlank @Size in DTOs for API validation.
     * Both layers of validation protect you differently.
     */
    private String username;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;
    // ALWAYS stored as BCrypt hash — NEVER plain text
    // "$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6..." (60 chars always)
    // Node.js: bcrypt.hash(password, 12) — same BCrypt algorithm

    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.USER;
    /*
     * @Enumerated(EnumType.STRING) → stores "USER", "ADMIN" as strings in DB
     * vs EnumType.ORDINAL → stores 0, 1, 2 (fragile — adding enum values changes ordering!)
     *
     * ALWAYS use EnumType.STRING in production.
     *
     * @Builder.Default → default value when using the builder pattern
     * Without this, User.builder().build() would have role = null
     *
     * Node.js equivalent:
     *   role: { type: String, enum: ['USER', 'ADMIN'], default: 'USER' }
     *
     * Java enums are COMPILE-TIME SAFE:
     *   user.setRole(Role.ADMIN);      ← compiles fine
     *   user.setRole("SUPERADMIN");    ← COMPILE ERROR (caught before runtime!)
     * This is a HUGE advantage over string enums in Node.js
     */

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "is_email_verified", nullable = false)
    @Builder.Default
    private boolean emailVerified = false;

    // ─── TIMESTAMPS ───────────────────────────────────────────────────

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    /*
     * @CreationTimestamp: Hibernate sets this automatically on INSERT
     * updatable = false: prevent this column from being changed on UPDATE
     * Mongoose equivalent: timestamps: true → createdAt
     */

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    // Hibernate automatically updates this on every UPDATE
    // Mongoose equivalent: timestamps: true → updatedAt

    // ─── SPRING SECURITY INTERFACE IMPLEMENTATION ─────────────────────

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        /*
         * Returns what this user is ALLOWED to do
         * "ROLE_USER", "ROLE_ADMIN" — Spring Security convention: always prefix ROLE_
         *
         * @PreAuthorize("hasRole('ADMIN')") checks for "ROLE_ADMIN" automatically
         *
         * Express equivalent:
         *   const checkRole = (role) => (req, res, next) => {
         *     if (req.user.role !== role) return res.status(403).json({...});
         *     next();
         *   };
         */
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isAccountNonLocked()      { return active; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()               { return active; }
    /*
     * These methods let Spring Security know account status.
     * isAccountNonLocked() returns !active → locked users can't login
     * You can extend this: add lockUntil timestamp for failed login lockouts
     */

    // ─── NESTED ENUM ──────────────────────────────────────────────────

    public enum Role {
        USER,
        ADMIN,
        MODERATOR
        /*
         * Nested enum — belongs here because it's tightly coupled to User.
         * Referenced as: User.Role.ADMIN
         *
         * Node.js: const ROLES = Object.freeze({ USER: 'USER', ADMIN: 'ADMIN' })
         * Java enum is superior — it's a real TYPE, not just strings.
         * You can add methods, fields, interfaces to Java enums.
         */
    }
}
