package com.company.ecommerce.common.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;

import java.util.Arrays;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  AOP — Aspect-Oriented Programming                                ║
 * ║  The most misunderstood concept in Spring. Let me kill that.      ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * AOP solves the CROSS-CUTTING CONCERN problem.
 *
 * WHAT IS A CROSS-CUTTING CONCERN?
 * Things that EVERY method in your app needs, but aren't the
 * method's actual job:
 *   → Logging every method call (who called what, with what args)
 *   → Timing every operation (how long did it take?)
 *   → Security checks before each method
 *   → Transaction management (Spring uses AOP internally for @Transactional!)
 *   → Retry logic
 *   → Rate limiting
 *   → Caching (Spring uses AOP internally for @Cacheable!)
 *
 * WITHOUT AOP — you'd repeat yourself EVERYWHERE:
 *   class UserServiceImpl {
 *     UserResponse createUser(CreateUserRequest req) {
 *       log.info(">>> createUser called with: {}", req);    // copy-paste
 *       StopWatch sw = new StopWatch(); sw.start();         // copy-paste
 *       try {
 *         var result = doActualWork(req);
 *         log.info("<<< createUser took {}ms", sw.getTotalTimeMillis()); // copy-paste
 *         return result;
 *       } catch (Exception e) {
 *         log.error("!!! createUser failed: {}", e.getMessage()); // copy-paste
 *         throw e;
 *       }
 *     }
 *     // ... same 10 lines in EVERY method of EVERY service
 *   }
 *
 * WITH AOP — write it ONCE, it applies everywhere:
 *   @Around("execution(* com.company..*Service*.*(..))")
 *   Object logAndTime(ProceedingJoinPoint pjp) { ... }
 *   // Done. Every service method is now logged and timed.
 *
 * ─────────────────────────────────────────────────────────────────────
 * MERN EQUIVALENT: Express middleware — but for ANY method, not just HTTP
 *
 *   // Express: middleware for HTTP requests
 *   const logMiddleware = (req, res, next) => {
 *     console.log(`>>> ${req.method} ${req.path}`);
 *     const start = Date.now();
 *     res.on('finish', () => {
 *       console.log(`<<< ${res.statusCode} took ${Date.now() - start}ms`);
 *     });
 *     next();
 *   };
 *   app.use(logMiddleware); // applied to all routes
 *
 *   // AOP in Spring: middleware for ANY method call (not just HTTP)
 *   // Applied via annotation processing — completely transparent to the method
 *
 * ─────────────────────────────────────────────────────────────────────
 * HOW AOP WORKS UNDER THE HOOD (important!):
 *
 * Spring creates a PROXY object that wraps your real bean.
 * When you inject UserService, you get a PROXY, not the real object.
 *
 *   Your code calls:        userService.createUser(req)
 *   What actually runs:     UserServiceProxy.createUser(req)
 *                           → runs @Before advice
 *                           → runs real UserServiceImpl.createUser(req)
 *                           → runs @After/@AfterReturning advice
 *
 * This proxy is created at startup — zero overhead at call time.
 * You NEVER see the proxy — it's completely transparent.
 *
 * Node.js equivalent concept: JavaScript Proxy object
 *   const proxy = new Proxy(userService, {
 *     get(target, prop) {
 *       return (...args) => {
 *         console.log(`Calling ${prop}`);
 *         return target[prop](...args);
 *       };
 *     }
 *   });
 * Same concept, Spring does it at the framework level for ALL beans.
 *
 * ─────────────────────────────────────────────────────────────────────
 * AOP TERMINOLOGY (5 terms to memorize):
 *
 * 1. ASPECT:    The class containing cross-cutting logic (this file)
 * 2. ADVICE:    The actual code to run (@Before, @After, @Around)
 * 3. POINTCUT:  Expression defining WHERE to apply advice (which methods)
 * 4. JOIN POINT: A specific method execution where advice can be applied
 * 5. WEAVING:   The process of applying aspects to target objects
 * ─────────────────────────────────────────────────────────────────────
 */
@Aspect      // "This class is an AOP Aspect"
@Component   // "Register as a Spring bean so it can be woven"
@Slf4j
public class LoggingAspect {

    /**
     * POINTCUT EXPRESSION — defines which methods to intercept.
     *
     * "execution(* com.company.ecommerce.domain..*Service*.*(..))"
     *
     * Breakdown of the expression:
     *   execution(          ← match method executions
     *     *                 ← any return type (void, String, User, etc.)
     *     com.company.ecommerce.domain.. ← in this package OR sub-packages (..)
     *     *Service*         ← class name contains "Service"
     *     .                 ← dot separator
     *     *                 ← any method name
     *     (..)              ← any parameters (0 or more, any types)
     *   )
     *
     * This matches: UserServiceImpl.createUser(), ProductServiceImpl.getById(), etc.
     * Does NOT match: UserController (not a *Service*), UserRepository (not *Service*)
     *
     * Other useful expressions:
     *   within(*..*Controller)       → all controllers
     *   @annotation(Transactional)   → methods annotated with @Transactional
     *   bean(userService*)           → beans whose name starts with "userService"
     */
    @Pointcut("execution(* com.company.ecommerce.domain..*Service*.*(..))")
    public void serviceLayer() {}
    // Reusable pointcut — referenced by name in advice methods below

    @Pointcut("execution(* com.company.ecommerce.domain..*Controller*.*(..))")
    public void controllerLayer() {}

    // ═══════════════════════════════════════════════════════════════════
    // @Around — the most powerful advice: wraps the ENTIRE method call
    // Equivalent to Express middleware with next() — you control execution
    // ═══════════════════════════════════════════════════════════════════

    @Around("serviceLayer()")
    public Object logAndTimeServiceMethod(ProceedingJoinPoint pjp) throws Throwable {
        /*
         * ProceedingJoinPoint = the method call being intercepted.
         * Like Express's (req, res, next):
         *   pjp.getArgs()              ← like req.body / req.params
         *   pjp.proceed()              ← like next() — actually run the method
         *   pjp.getSignature()         ← method name and class
         *
         * CRITICAL: If you don't call pjp.proceed(), the real method NEVER runs!
         * You could use this for caching: check cache first, only proceed() if miss.
         * Spring's @Cacheable does exactly this with AOP.
         */
        String className  = pjp.getTarget().getClass().getSimpleName();
        String methodName = pjp.getSignature().getName();
        Object[] args     = pjp.getArgs();

        log.debug(">>> {}.{}() called with: {}",
            className, methodName,
            sanitizeArgs(args)  // remove passwords, tokens from logs!
        );

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        try {
            Object result = pjp.proceed();  // ← Run the actual service method (like next())
            stopWatch.stop();

            log.debug("<<< {}.{}() completed in {}ms",
                className, methodName, stopWatch.getTotalTimeMillis());

            // PERFORMANCE ALERT: if a method takes > 1 second, it's worth investigating
            if (stopWatch.getTotalTimeMillis() > 1000) {
                log.warn("SLOW METHOD: {}.{}() took {}ms — investigate!",
                    className, methodName, stopWatch.getTotalTimeMillis());
            }

            return result;

        } catch (Exception e) {
            stopWatch.stop();
            log.error("!!! {}.{}() FAILED after {}ms: {}",
                className, methodName,
                stopWatch.getTotalTimeMillis(),
                e.getMessage());
            throw e;  // Re-throw — don't swallow exceptions!
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // @Before — runs BEFORE the method. Cannot stop execution (use @Around for that).
    // ═══════════════════════════════════════════════════════════════════

    @Before("controllerLayer()")
    public void logControllerEntry(JoinPoint jp) {
        /*
         * JoinPoint (not ProceedingJoinPoint) — read-only, cannot call proceed().
         * Used for @Before and @After advice.
         *
         * Express equivalent:
         *   app.use((req, res, next) => {
         *     console.log(`${req.method} ${req.path} - ${req.ip}`);
         *     next();
         *   });
         */
        log.debug("[HTTP] → {}.{}()",
            jp.getTarget().getClass().getSimpleName(),
            jp.getSignature().getName());
    }

    // ═══════════════════════════════════════════════════════════════════
    // @AfterReturning — runs after method RETURNS SUCCESSFULLY (not on exception)
    // ═══════════════════════════════════════════════════════════════════

    @AfterReturning(
        pointcut = "controllerLayer()",
        returning = "returnValue"
        // "returnValue" = the method's return value — injected as parameter
    )
    public void logControllerExit(JoinPoint jp, Object returnValue) {
        log.debug("[HTTP] ← {}.{}() → {}",
            jp.getTarget().getClass().getSimpleName(),
            jp.getSignature().getName(),
            returnValue != null ? returnValue.getClass().getSimpleName() : "void");
    }

    // ═══════════════════════════════════════════════════════════════════
    // @AfterThrowing — runs ONLY when the method throws an exception
    // ═══════════════════════════════════════════════════════════════════

    @AfterThrowing(
        pointcut = "serviceLayer()",
        throwing = "exception"
    )
    public void logServiceException(JoinPoint jp, Exception exception) {
        log.error("[EXCEPTION] {}.{}() threw: {} — \"{}\"",
            jp.getTarget().getClass().getSimpleName(),
            jp.getSignature().getName(),
            exception.getClass().getSimpleName(),
            exception.getMessage());
        /*
         * This catches ALL service exceptions, not just the ones you handle.
         * Centralized exception telemetry — could send to Sentry, Datadog, etc.
         * Express equivalent: error-handling middleware (app.use((err, req, res, next) => {}))
         */
    }

    // ─── SECURITY: Strip sensitive data before logging ────────────────
    private Object[] sanitizeArgs(Object[] args) {
        /*
         * NEVER log: passwords, tokens, credit cards, SSNs
         * This converts args to strings but masks sensitive objects.
         *
         * Simple approach: only log class names, not full object contents.
         * Production: use a proper log masking library (logback-mask, etc.)
         */
        return Arrays.stream(args)
            .map(arg -> {
                if (arg == null) return "null";
                String className = arg.getClass().getSimpleName();
                // Objects with "Password" or "Token" in their class name → redacted
                if (className.toLowerCase().contains("password")
                    || className.toLowerCase().contains("token")
                    || className.toLowerCase().contains("login")) {
                    return "[REDACTED:" + className + "]";
                }
                return className + "(" + (arg.toString().length() > 50
                    ? arg.toString().substring(0, 50) + "..." : arg.toString()) + ")";
            })
            .toArray();
    }
}
