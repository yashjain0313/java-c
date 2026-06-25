package com.company.ecommerce.common.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  EVENT LISTENER — Reacts to domain events                         ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * This class has NO idea how the user was registered.
 * It doesn't know about AuthService, RegisterRequest, or JWT.
 * It only cares about: "a user was registered → do my job."
 *
 * This is the OPEN/CLOSED PRINCIPLE (SOLID):
 *   "Open for extension, closed for modification."
 *   → Add behavior: add a new Listener class (open for extension)
 *   → No need to change AuthService (closed for modification)
 *
 * MERN equivalent:
 *   // In server.js or app.js (bootstrap):
 *   emitter.on('user:registered', async (user) => {
 *     // This is one "listener" file — separate from auth logic
 *     await sendWelcomeEmail(user.email);
 *     logger.info(`Welcome email queued for ${user.email}`);
 *   });
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class UserEventListener {

    // ─── LISTENER 1: Welcome Email ────────────────────────────────────

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    /*
     * @TransactionalEventListener vs @EventListener — CRITICAL difference:
     *
     * @EventListener:
     *   Fires IMMEDIATELY when event is published (inside the transaction).
     *   Problem: if the transaction ROLLS BACK after, you already sent the email!
     *   → User gets welcome email for an account that doesn't exist in DB.
     *
     * @TransactionalEventListener(phase = AFTER_COMMIT):
     *   Fires ONLY after the transaction SUCCESSFULLY COMMITS.
     *   If register() rolls back → this never fires → no ghost welcome email.
     *   This is almost always what you want for post-registration side effects.
     *
     * AFTER_COMMIT: run after successful commit  ← most common
     * AFTER_ROLLBACK: run if transaction rolled back (for cleanup)
     * AFTER_COMPLETION: run after commit OR rollback
     *
     * Node.js: no built-in equivalent — you'd manually put the emit() call
     * AFTER the await User.save() and only if it succeeded:
     *   const user = await User.create(data);  // may throw
     *   emitter.emit('user:registered', user);  // only reached if save succeeded
     * Spring's @TransactionalEventListener handles this more robustly.
     *
     * ─────────────────────────────────────────────────────────────────
     * @Async: runs this listener on a SEPARATE THREAD (thread pool).
     *
     * WHY async for email?
     * Sending email takes 200-500ms (network call to SMTP/SendGrid/AWS SES).
     * Without @Async: user's register() HTTP request waits 500ms for email.
     * With @Async: register() returns 201 in ~50ms, email sends in background.
     *
     * Node.js: naturally async — but you'd still do:
     *   app.post('/register', async (req, res) => {
     *     const user = await createUser(req.body);
     *     res.status(201).json(user);          // respond immediately
     *     sendWelcomeEmail(user.email);         // fire-and-forget (no await)
     *   });
     *
     * Java with @Async = same "fire and forget" pattern, but framework-managed.
     * The thread pool is configured in EcommerceApplication (@EnableAsync) or
     * in a TaskExecutorConfig bean.
     */
    public void onUserRegistered_sendWelcomeEmail(UserRegisteredEvent event) {
        log.info("[ASYNC] Sending welcome email to: {}", event.getUser().getEmail());
        try {
            // In production: inject EmailService and call it here
            // emailService.sendWelcomeEmail(event.getUser());
            // For now: simulate with sleep
            Thread.sleep(200); // simulates network call to email provider
            log.info("[ASYNC] Welcome email sent to: {}", event.getUser().getEmail());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Email sending interrupted for: {}", event.getUser().getEmail());
        }
    }

    // ─── LISTENER 2: Analytics Tracking ─────────────────────────────

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void onUserRegistered_trackAnalytics(UserRegisteredEvent event) {
        /*
         * Same event, COMPLETELY SEPARATE handler.
         * Spring calls BOTH listeners for the same event.
         * They run on different threads (both @Async).
         *
         * Node.js emitter.on() allows multiple listeners too:
         *   emitter.on('user:registered', sendEmail);
         *   emitter.on('user:registered', trackAnalytics);
         *   emitter.emit('user:registered', user); // both fire
         */
        log.info("[ASYNC] Tracking registration analytics for user: {}",
            event.getUser().getId());
        // In production: send event to Mixpanel, Amplitude, Segment etc.
    }

    // ─── LISTENER 3: Audit Log (SYNCHRONOUS — intentional) ───────────

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    // NO @Async here — audit log must be synchronous for reliability
    public void onUserRegistered_writeAuditLog(UserRegisteredEvent event) {
        /*
         * Audit log is synchronous because:
         *   → It must complete before we consider registration "done"
         *   → Async failures are silently lost — bad for audit trails
         *   → Audit inserts are fast (single DB write) — no need for async
         *
         * Rule of thumb:
         *   @Async: slow I/O side effects (email, SMS, analytics, notifications)
         *   Sync:   critical side effects (audit logs, inventory updates)
         */
        log.info("[AUDIT] New user registered: id={}, email={}, role={}, at={}",
            event.getUser().getId(),
            event.getUser().getEmail(),
            event.getUser().getRole(),
            event.getTimestamp());
        // In production: write to audit_log table
    }
}
