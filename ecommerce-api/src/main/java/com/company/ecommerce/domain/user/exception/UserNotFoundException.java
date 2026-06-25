package com.company.ecommerce.domain.user.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  DOMAIN EXCEPTION — Type-Safe Error Handling                      ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Custom error class
 *
 *   // Node.js:
 *   class UserNotFoundError extends Error {
 *     constructor(message) {
 *       super(message);
 *       this.name = 'UserNotFoundError';
 *       this.statusCode = 404;
 *     }
 *   }
 *
 *   // Used:
 *   throw new UserNotFoundError(`User ${id} not found`);
 *
 *   // Caught in Express error middleware:
 *   app.use((err, req, res, next) => {
 *     if (err.name === 'UserNotFoundError') {
 *       return res.status(404).json({ error: err.message });
 *     }
 *   });
 *
 * Java has TYPED exceptions — you catch by TYPE, not by checking .name
 *   catch (UserNotFoundException e) { ... }   ← precise
 *   catch (ProductNotFoundException e) { ... } ← different handler
 *
 * Compiler enforces the hierarchy — you CAN'T accidentally throw the
 * wrong exception type. This is a significant safety advantage.
 *
 * ─────────────────────────────────────────────────────────────────────
 * RuntimeException vs Exception:
 *
 * Exception (CHECKED):
 *   Must be declared: void doSomething() throws Exception
 *   Caller MUST handle or re-throw
 *   For: IO errors, SQL errors (things outside your control)
 *
 * RuntimeException (UNCHECKED):
 *   No declaration needed
 *   Caller can catch but doesn't have to
 *   For: business logic violations (not found, validation failed, etc.)
 *
 * RULE: Use RuntimeException for domain/business exceptions.
 *       Use checked exceptions for recoverable IO/infrastructure issues.
 *
 * Our GlobalExceptionHandler catches all RuntimeExceptions centrally.
 * ─────────────────────────────────────────────────────────────────────
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
// @ResponseStatus: if this exception reaches the controller UNHANDLED,
// Spring automatically returns 404. But in practice, GlobalExceptionHandler
// catches it first and sends our standardized ApiResponse format.
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }

    public UserNotFoundException(String message, Throwable cause) {
        super(message, cause);
        // Cause = the underlying exception that triggered this one
        // Useful for logging the full chain: "User not found" caused by "DB timeout"
    }
}
