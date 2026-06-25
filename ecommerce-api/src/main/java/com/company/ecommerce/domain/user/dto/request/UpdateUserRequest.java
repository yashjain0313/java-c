package com.company.ecommerce.domain.user.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  UPDATE DTO — Partial Update (PATCH semantics)                    ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * All fields are OPTIONAL here. null = "not provided, don't update".
 *
 * WHY no email/password here?
 * Changing email and password are sensitive operations.
 * They need their OWN dedicated endpoints with extra steps:
 *   - Change email: verify new email (send confirmation)
 *   - Change password: verify current password first
 *
 * This DTO covers only "safe" profile fields.
 *
 * Mongoose equivalent:
 *   // PATCH /api/users/:id
 *   const { username, firstName, lastName } = req.body;
 *   const updateFields = {};
 *   if (username)  updateFields.username  = username;
 *   if (firstName) updateFields.firstName = firstName;
 *   if (lastName)  updateFields.lastName  = lastName;
 *   await User.findByIdAndUpdate(id, { $set: updateFields });
 *
 * In Spring, we handle the "only update non-null" logic in UserMapper.
 */
@Data
public class UpdateUserRequest {

    @Size(min = 3, max = 50)
    private String username;   // null = "don't update"

    @Size(max = 50)
    private String firstName;

    @Size(max = 50)
    private String lastName;
}
