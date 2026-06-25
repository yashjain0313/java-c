package com.company.ecommerce.domain.user.dto.response;

import com.company.ecommerce.domain.user.entity.User;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  RESPONSE DTO — What the Client Receives                          ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * NEVER return raw entities to clients. Period.
 * Entities can contain:
 *   → password (HUGE security issue)
 *   → internal flags not meant for clients
 *   → lazy-loaded relations causing serialization errors
 *   → DB internals (@Version, @RowVersion for optimistic locking)
 *
 * Express equivalent:
 *   // What you manually do:
 *   const { password, __v, internalFlag, ...safeUser } = user.toObject();
 *   res.json(safeUser);
 *
 *   // OR with Mongoose transform:
 *   userSchema.set('toJSON', {
 *     transform: (doc, ret) => {
 *       delete ret.password;
 *       return ret;
 *     }
 *   });
 *
 * Spring: explicit DTO is cleaner — you SEE exactly what's returned.
 *
 * @Builder — enables: UserResponse.builder().id("123").email("j@j.com").build()
 * Useful in service/mapper layers to construct responses safely.
 */
@Data
@Builder
public class UserResponse {

    private String id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private User.Role role;
    private boolean active;
    private boolean emailVerified;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ↑ Notice: NO password field. Intentional.
    // Even if someone accidentally tries to set it, the field doesn't exist.
}
