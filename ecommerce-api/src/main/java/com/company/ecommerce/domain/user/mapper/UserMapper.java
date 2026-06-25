package com.company.ecommerce.domain.user.mapper;

import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.request.UpdateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import com.company.ecommerce.domain.user.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  MAPPER — Transform Between Layers                                ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Handles all conversions between:
 *   DTO → Entity    (incoming request → database object)
 *   Entity → DTO    (database object → outgoing response)
 *
 * WHY a dedicated mapper class instead of doing it inline?
 *   1. DRY: mapping logic in one place
 *   2. Testable: test the mapping independently
 *   3. Readable: service code is cleaner
 *
 * In production projects: use MapStruct library.
 * MapStruct generates this mapping code at COMPILE TIME via annotation processing.
 * Zero runtime overhead, IDE-safe, type-checked.
 *
 *   // MapStruct version:
 *   @Mapper(componentModel = "spring")
 *   public interface UserMapper {
 *     User toEntity(CreateUserRequest request);
 *     UserResponse toResponse(User user);
 *   }
 *   // MapStruct generates the implementation automatically!
 *
 * We write it manually here for learning purposes.
 *
 * Node.js equivalent: usually done inline with destructuring.
 * Java needs explicit mapping because types are strict.
 *
 * @Component: register as Spring bean (injectable)
 */
@Component
public class UserMapper {

    /**
     * CreateUserRequest (API input) → User (JPA entity)
     * Called in service before saving to DB.
     */
    public User toEntity(CreateUserRequest request) {
        return User.builder()
            .username(request.getUsername())
            .email(request.getEmail().toLowerCase().trim())  // normalize
            .password(request.getPassword())  // will be BCrypt-hashed in service
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            // role, active, emailVerified → use @Builder.Default values from entity
            .build();
        /*
         * Builder pattern:
         *   User.builder()          ← create a UserBuilder
         *     .username("john")     ← set field
         *     .email("j@j.com")
         *     .build();             ← create the User object
         *
         * Safer than constructor with 10 params (easy to swap args accidentally).
         * Named parameters make the code self-documenting.
         *
         * Node.js equivalent: new User({ username: 'john', email: 'j@j.com' })
         * Java needs Builder because constructor args have no names.
         */
    }

    /**
     * User (JPA entity) → UserResponse (API output)
     * Called before returning data to client.
     * NEVER skip this — always sanitize what goes back to the client.
     */
    public UserResponse toResponse(User user) {
        return UserResponse.builder()
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .role(user.getRole())
            .active(user.isActive())
            .emailVerified(user.isEmailVerified())
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            // password → NOT included. Intentional.
            .build();
    }

    /**
     * UpdateUserRequest → mutate existing User entity (PATCH)
     * Only updates fields that are NOT null/blank.
     * null = "client didn't provide this field, keep existing value"
     */
    public void updateEntityFromRequest(UpdateUserRequest request, User user) {
        /*
         * PATCH pattern: only update provided fields.
         *
         * Mongoose equivalent:
         *   if (req.body.username)  user.username  = req.body.username;
         *   if (req.body.firstName) user.firstName = req.body.firstName;
         *   await user.save();
         *
         * StringUtils.hasText() = not null AND not empty AND not whitespace
         * More reliable than null-check alone.
         */
        if (StringUtils.hasText(request.getUsername())) {
            user.setUsername(request.getUsername());
        }
        if (StringUtils.hasText(request.getFirstName())) {
            user.setFirstName(request.getFirstName());
        }
        if (StringUtils.hasText(request.getLastName())) {
            user.setLastName(request.getLastName());
        }
        // @UpdateTimestamp handles updatedAt automatically — no need to set it here
    }
}
