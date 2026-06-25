package com.company.ecommerce.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  CUSTOM VALIDATION ANNOTATION                                     ║
 * ║  Building your own @StrongPassword constraint                     ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * You've used @NotBlank, @Email, @Size — those are built-in.
 * Custom annotations let you build YOUR OWN constraints with
 * complex business rules, usable anywhere with a single annotation.
 *
 * MERN EQUIVALENT: Custom Joi validator or class-validator decorator
 *
 *   // Joi custom validator:
 *   const strongPassword = Joi.string().custom((value, helpers) => {
 *     if (!/(?=.*[A-Z])/.test(value)) return helpers.error('any.invalid');
 *     if (!/(?=.*[0-9])/.test(value)) return helpers.error('any.invalid');
 *     if (!/(?=.*[@$!%*?&])/.test(value)) return helpers.error('any.invalid');
 *     return value;
 *   }, 'strong password');
 *
 *   // NestJS class-validator custom decorator (CLOSEST to Java):
 *   function IsStrongPassword(validationOptions?: ValidationOptions) {
 *     return ValidateBy({
 *       name: 'IS_STRONG_PASSWORD',
 *       validator: {
 *         validate(value) {
 *           return /(?=.*[A-Z])(?=.*[0-9])(?=.*[@$!%*?&])/.test(value);
 *         },
 *         defaultMessage() { return 'Password must contain uppercase, number, and symbol'; }
 *       }
 *     }, validationOptions);
 *   }
 *   // Usage: @IsStrongPassword() password: string;
 *
 * Java's version is more verbose BUT:
 *   → Applied at compile time via annotation processing
 *   → Works everywhere: DTOs, method params, entity fields
 *   → Reusable across all projects
 *   → IDE understands it (autocomplete, error highlighting)
 *
 * ─────────────────────────────────────────────────────────────────────
 * HOW TO CREATE A CUSTOM ANNOTATION: 2 files needed
 *   1. The annotation interface (this file) — defines the annotation
 *   2. The validator class                  — implements the logic
 * ─────────────────────────────────────────────────────────────────────
 */
@Documented
// @Documented: annotation appears in generated Javadoc — shows up in IDE hover tooltips

@Constraint(validatedBy = StrongPasswordValidator.class)
// @Constraint: "This annotation IS a validation constraint"
// validatedBy: "Use StrongPasswordValidator.class to do the actual checking"

@Target({ElementType.FIELD, ElementType.PARAMETER})
// @Target: WHERE can this annotation be used?
//   FIELD:     @StrongPassword String password;  (on class fields)
//   PARAMETER: public void setPassword(@StrongPassword String pw) {...}
// If you add ElementType.TYPE: can be put on a whole class

@Retention(RetentionPolicy.RUNTIME)
// @Retention: HOW LONG does this annotation survive?
//   RUNTIME: available at runtime (via reflection) — needed for validators!
//   CLASS:   in .class file but not available at runtime
//   SOURCE:  only in source, stripped by compiler (like @Override)
// Bean Validation needs RUNTIME to call the validator.
public @interface StrongPassword {
    /*
     * @interface = "annotation type" declaration in Java.
     * Not a regular interface! Annotations are their own type in Java.
     * Node.js: there's no equivalent syntax — annotations are unique to Java/TS decorators.
     */

    // ─── Required annotation attributes ──────────────────────────────
    // These three are MANDATORY for every Bean Validation annotation:

    String message() default "Password must be 8-100 chars and contain: uppercase, lowercase, digit, special char (@$!%*?&)";
    // "message()" defines the error message shown when validation fails.
    // default = what to show if user doesn't specify a custom message.
    // Usage: @StrongPassword(message = "Choose a stronger password") — override default.
    // OR: @StrongPassword — uses the default message.

    Class<?>[] groups() default {};
    // "groups()" — validation groups (advanced: run only certain validations in certain contexts)
    // e.g., run ALL validations on create, but only some on update.
    // Leave empty for most use cases.

    Class<? extends Payload>[] payload() default {};
    // "payload()" — attach metadata to a constraint (e.g., severity level)
    // Rarely used in practice. Always include for API contract compliance.

    // ─── Optional custom attributes ───────────────────────────────────

    int minLength() default 8;
    int maxLength() default 100;
    // Custom attributes — accessible in the validator as:
    // constraintAnnotation.minLength()
    // Usage: @StrongPassword(minLength = 12) for higher security endpoints
}
