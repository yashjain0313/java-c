package com.company.ecommerce.common.async;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  @ASYNC — Non-blocking Background Execution                       ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * WHAT @ASYNC DOES:
 * Annotate a method with @Async and Spring runs it on a SEPARATE THREAD.
 * The caller returns immediately — it doesn't wait for the method to finish.
 *
 * ─────────────────────────────────────────────────────────────────────
 * MERN EQUIVALENT: the fire-and-forget pattern
 *
 *   // Express — async email, don't await:
 *   router.post('/register', async (req, res) => {
 *     const user = await createUser(req.body);
 *     res.status(201).json(user);           // respond immediately ← request done
 *     sendWelcomeEmail(user.email);         // no await — runs in background
 *   });
 *
 *   // Or with explicit Promise (closer to Java's CompletableFuture):
 *   const emailPromise = sendWelcomeEmail(user.email); // starts async
 *   // ... do other work ...
 *   const result = await emailPromise; // wait for it later
 *
 * Java @Async returns CompletableFuture<T> — equivalent to Promise<T>
 * The method body runs on a worker thread, not the main request thread.
 *
 * ─────────────────────────────────────────────────────────────────────
 * JAVA THREAD MODEL vs NODE.JS EVENT LOOP (critical concept!):
 *
 * Node.js:
 *   Single thread + Event Loop
 *   I/O is non-blocking by default (callbacks, Promises, async/await)
 *   All async operations use the SAME thread via event loop
 *   Never block the event loop! (crypto, heavy computation = use worker_threads)
 *
 * Java:
 *   Multi-threaded by design
 *   Each HTTP request: handled on its own thread (Tomcat thread pool, default 200 threads)
 *   @Async: offloads work to ANOTHER thread pool (configured separately)
 *   Thread pools: bounded queues prevent OutOfMemoryError from unlimited tasks
 *
 *   Spring's default @Async thread pool:
 *     CorePoolSize:  8 threads (always running)
 *     MaxPoolSize:   Integer.MAX_VALUE (dangerous! configure this!)
 *     QueueCapacity: Integer.MAX_VALUE (dangerous! configure this!)
 *
 *   Production config (override in @Configuration class):
 *     @Bean
 *     ThreadPoolTaskExecutor taskExecutor() {
 *         var executor = new ThreadPoolTaskExecutor();
 *         executor.setCorePoolSize(5);
 *         executor.setMaxPoolSize(20);
 *         executor.setQueueCapacity(100);
 *         executor.setThreadNamePrefix("async-");
 *         executor.setRejectedExecutionHandler(new CallerRunsPolicy());
 *         // CallerRunsPolicy: if queue full, caller thread runs the task (no tasks dropped)
 *         executor.initialize();
 *         return executor;
 *     }
 *
 * ─────────────────────────────────────────────────────────────────────
 * THREE @ASYNC PATTERNS:
 *
 * 1. Fire and forget:            void sendEmail()
 *    Caller doesn't care about result.
 *    Node.js: sendEmail() // no await
 *
 * 2. Future (check later):       Future<Boolean> sendEmail()
 *    Caller can check if it's done, but blocks when getting result.
 *    Node.js: const p = sendEmail(); // don't await here, await later
 *
 * 3. CompletableFuture (compose): CompletableFuture<Boolean> sendEmail()
 *    Non-blocking composition — chain .thenApply(), .thenAccept()
 *    Node.js: promise.then().then().catch() — EXACT same concept!
 * ─────────────────────────────────────────────────────────────────────
 */
@Service
@Slf4j
public class NotificationService {

    // ─── PATTERN 1: Fire and Forget ───────────────────────────────────

    @Async
    public void sendWelcomeEmailAsync(String email, String username) {
        /*
         * Returns void — caller gets nothing back.
         * This method runs on a worker thread after this line in the caller:
         *   notificationService.sendWelcomeEmailAsync(email, username);
         *   // caller immediately moves to next line — this method is still running!
         *
         * Node.js equivalent: sendEmail(email, username) // no await
         */
        log.info("[ASYNC Thread: {}] Sending welcome email to {}",
            Thread.currentThread().getName(), email);
        // Thread.currentThread().getName() → prints "async-1" or "async-2" etc.
        // Proves this runs on a different thread than the request thread.

        try {
            simulateEmailSend(email);
            log.info("[ASYNC] Welcome email delivered to: {}", email);
        } catch (Exception e) {
            log.error("[ASYNC] Failed to send welcome email to {}: {}", email, e.getMessage());
            // IMPORTANT: exceptions in @Async methods are NOT propagated to caller!
            // The caller has already moved on. You MUST handle them here.
            // In production: retry logic, dead-letter queue, alert on failure.
        }
    }

    // ─── PATTERN 2: CompletableFuture (Promise-style) ─────────────────

    @Async
    public CompletableFuture<Boolean> sendPasswordResetEmailAsync(String email, String token) {
        /*
         * CompletableFuture<Boolean> ≈ Promise<boolean> in JavaScript.
         *
         * Caller usage:
         *   CompletableFuture<Boolean> future = notificationService.sendPasswordResetEmailAsync(email, token);
         *   // ... do other work while email sends in background ...
         *   boolean sent = future.get(); // blocks until done (like await promise)
         *
         *   OR non-blocking:
         *   future.thenAccept(sent -> log.info("Email sent: {}", sent));
         *   // Like: promise.then(sent => console.log('Email sent:', sent))
         *
         * Node.js: same async/await pattern — just typed in Java.
         */
        log.info("[ASYNC Thread: {}] Sending password reset to {}",
            Thread.currentThread().getName(), email);

        try {
            simulateEmailSend(email);
            return CompletableFuture.completedFuture(true);
            // Like: return Promise.resolve(true)

        } catch (Exception e) {
            log.error("[ASYNC] Password reset email failed for {}: {}", email, e.getMessage());
            return CompletableFuture.completedFuture(false);
            // Like: return Promise.resolve(false)  — don't reject, return failure flag
        }
    }

    // ─── PATTERN 3: Combining multiple async operations ───────────────

    public void sendOrderConfirmation(String email, String orderId) {
        /*
         * Not @Async itself — but calls multiple async operations.
         * Uses CompletableFuture.allOf() to wait for ALL to finish.
         *
         * Node.js: Promise.all([sendEmail(), sendSms(), notifyWarehouse()])
         */
        CompletableFuture<Boolean> emailFuture = sendOrderEmailAsync(email, orderId);
        CompletableFuture<Boolean> smsFuture   = sendOrderSmsAsync(email, orderId);

        CompletableFuture.allOf(emailFuture, smsFuture)
            .thenRun(() -> log.info("All order notifications sent for order: {}", orderId));
        // .thenRun() runs after ALL futures complete — like Promise.all().then()
        // This doesn't block — it's a callback.
    }

    @Async
    public CompletableFuture<Boolean> sendOrderEmailAsync(String email, String orderId) {
        log.info("[ASYNC] Sending order email for order: {}", orderId);
        simulateEmailSend(email);
        return CompletableFuture.completedFuture(true);
    }

    @Async
    public CompletableFuture<Boolean> sendOrderSmsAsync(String phoneOrEmail, String orderId) {
        log.info("[ASYNC] Sending order SMS for order: {}", orderId);
        // Simulate SMS via Twilio etc.
        return CompletableFuture.completedFuture(true);
    }

    // ─── SIMULATION ───────────────────────────────────────────────────

    private void simulateEmailSend(String email) {
        try {
            Thread.sleep(300); // simulate 300ms SMTP call
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
