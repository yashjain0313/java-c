package com.company.ecommerce.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  CONSTRAINT VALIDATOR — The implementation of @StrongPassword     ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * ConstraintValidator<A, T>:
 *   A = the annotation type   → StrongPassword
 *   T = the type to validate  → String (the password field is a String)
 *
 * This class is instantiated ONCE by Spring and reused for all validations.
 * Keep it stateless — don't store request-specific data in fields.
 */
public class StrongPasswordValidator
    implements ConstraintValidator<StrongPassword, String> {

    private int minLength;
    private int maxLength;

    @Override
    public void initialize(StrongPassword annotation) {
        /*
         * Called ONCE when validator is created.
         * Read the annotation's custom attributes here.
         *
         * @StrongPassword(minLength = 12)
         *   → annotation.minLength() returns 12
         *   → this.minLength = 12
         */
        this.minLength = annotation.minLength();  // default: 8
        this.maxLength = annotation.maxLength();  // default: 100
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        /*
         * Called for EVERY validation check.
         * Return true  = valid   (Spring does nothing)
         * Return false = invalid (Spring uses the message from @StrongPassword)
         *
         * context: allows building CUSTOM error messages (optional).
         * Without context: uses the default message from the annotation.
         *
         * Node.js Joi equivalent:
         *   .custom((value, helpers) => {
         *     if (!isValid(value)) return helpers.error('any.invalid');
         *     return value;
         *   })
         */

        // null is allowed — use @NotNull separately for null check.
        // Separation of concerns: each annotation does ONE thing.
        if (password == null) return true;

        if (password.length() < minLength || password.length() > maxLength) {
            // Custom message with actual values
            buildCustomMessage(context,
                "Password must be between " + minLength + " and " + maxLength + " characters");
            return false;
        }

        if (!password.matches(".*[A-Z].*")) {
            buildCustomMessage(context, "Password must contain at least one uppercase letter");
            return false;
        }

        if (!password.matches(".*[a-z].*")) {
            buildCustomMessage(context, "Password must contain at least one lowercase letter");
            return false;
        }

        if (!password.matches(".*\\d.*")) {
            buildCustomMessage(context, "Password must contain at least one digit");
            return false;
        }

        if (!password.matches(".*[@$!%*?&].*")) {
            buildCustomMessage(context,
                "Password must contain at least one special character (@$!%*?&)");
            return false;
        }

        return true;  // All checks passed
    }

    private void buildCustomMessage(ConstraintValidatorContext context, String message) {
        /*
         * Override the default annotation message with a specific one.
         * Tells the user EXACTLY what's missing — much better UX than
         * "Password is invalid" (which says nothing).
         *
         * Without this: all failures show the @StrongPassword default message.
         * With this:    each failure shows exactly what rule was violated.
         */
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
            .addConstraintViolation();
    }
}
