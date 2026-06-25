package com.company.ecommerce.common.event;

import com.company.ecommerce.domain.user.entity.User;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  DOMAIN EVENT — UserRegisteredEvent                               ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * WHAT IS A DOMAIN EVENT?
 * "Something significant happened in the domain."
 * UserRegisteredEvent = "A new user just registered. Whoever cares, react to it."
 *
 * WHY EVENTS instead of direct method calls?
 *
 * WITHOUT events (tight coupling — bad):
 *   class AuthServiceImpl {
 *     void register(RegisterRequest req) {
 *       User user = save(req);
 *       emailService.sendWelcomeEmail(user);    // ← direct call
 *       analyticsService.trackRegistration(user); // ← direct call
 *       slackService.notifyNewUser(user);        // ← direct call
 *       // Now AuthService depends on 3 other services.
 *       // Add another feature? Edit AuthService again.
 *       // Test AuthService? Must mock 3 services.
 *     }
 *   }
 *
 * WITH events (loose coupling — good):
 *   class AuthServiceImpl {
 *     void register(RegisterRequest req) {
 *       User user = save(req);
 *       eventPublisher.publishEvent(new UserRegisteredEvent(user));
 *       // AuthService is done. It doesn't know or care what happens next.
 *     }
 *   }
 *   // Separately:
 *   class EmailListener   { @EventListener void on(UserRegisteredEvent e) { ... } }
 *   class AnalyticsListener { @EventListener void on(UserRegisteredEvent e) { ... } }
 *   // Add Slack notification? Add ONE new listener class. Zero changes to AuthService.
 *
 * ─────────────────────────────────────────────────────────────────────
 * MERN EQUIVALENT: Node.js EventEmitter
 *
 *   const EventEmitter = require('events');
 *   const emitter = new EventEmitter();
 *
 *   // Publishing (in auth service):
 *   emitter.emit('user:registered', { user, timestamp: new Date() });
 *
 *   // Listening (in email service):
 *   emitter.on('user:registered', async ({ user }) => {
 *     await sendWelcomeEmail(user.email);
 *   });
 *
 * Spring's ApplicationEvent is the same concept but:
 *   → TYPE-SAFE: you subscribe to a specific Java class, not a string name
 *   → TRANSACTIONAL: use @TransactionalEventListener to fire AFTER commit
 *   → ASYNC: add @Async on listener → runs on separate thread
 *   → TESTABLE: easily test publisher and listener independently
 *
 * ─────────────────────────────────────────────────────────────────────
 * SYSTEM DESIGN NOTE:
 * This is the foundation of EVENT-DRIVEN ARCHITECTURE.
 * In microservices, the same pattern scales to Kafka/RabbitMQ:
 *   - Within one service: Spring ApplicationEvent (in-memory, synchronous)
 *   - Across services:    Kafka/RabbitMQ (network, async, durable)
 * The domain event concept is the same at both scales.
 * ─────────────────────────────────────────────────────────────────────
 */
@Getter
public class UserRegisteredEvent extends ApplicationEvent {
    /*
     * ApplicationEvent = Spring's base class for all application events.
     * "source" (in parent) = the object that PUBLISHED this event.
     * We store the actual useful data (the User) separately.
     */

    private final User user;
    private final long timestamp;

    public UserRegisteredEvent(Object source, User user) {
        super(source);      // source = AuthServiceImpl instance (who fired this event)
        this.user      = user;
        this.timestamp = System.currentTimeMillis();
    }
}
