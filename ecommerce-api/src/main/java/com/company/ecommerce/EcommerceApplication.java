package com.company.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  ENTRY POINT — The Application Bootstrap                          ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Your server.js / index.js
 *
 *   // Express version:
 *   const express = require('express');
 *   const app = express();
 *   app.use(express.json());
 *   app.use('/api/users', userRouter);
 *   app.listen(3000, () => console.log('Server running on port 3000'));
 *
 * Spring Boot does ALL of that from this one line:
 *   SpringApplication.run(EcommerceApplication.class, args);
 *
 * ─────────────────────────────────────────────────────────────────────
 * @SpringBootApplication = 3 powerful annotations combined:
 *
 * 1. @Configuration
 *    "This class can define beans (objects Spring manages)"
 *    Like: module.exports = { ... }
 *
 * 2. @EnableAutoConfiguration  ← Spring Boot's killer feature
 *    "Look at what's on the classpath and configure automatically"
 *    - See spring-data-jpa jar? → auto-configure JPA, Hibernate, HikariCP
 *    - See spring-security jar? → auto-configure security filter chain
 *    - See postgresql driver?   → auto-configure DataSource
 *    - See redis jar?           → auto-configure Redis connection
 *    This is why Spring Boot feels magical vs raw Spring.
 *
 * 3. @ComponentScan
 *    "Scan all sub-packages and find beans to register"
 *    Finds: @Service, @Repository, @Controller, @Component classes
 *    Like: automatically require()-ing all your route/service files
 *
 * ─────────────────────────────────────────────────────────────────────
 * HOW SPRING STARTS (what happens inside SpringApplication.run):
 *
 *  1. Create ApplicationContext (the IoC container — like a giant Map)
 *  2. Load application.yml / application.properties
 *  3. Scan for @Component classes and register them as beans
 *  4. Inject dependencies into each bean (Dependency Injection)
 *  5. Run auto-configurations (JPA, Security, Redis, etc.)
 *  6. Start embedded Tomcat on port 8080
 *  7. Deploy your application
 *  8. Print startup banner ← the thing you see in the console
 *
 * Total startup time: ~3-8 seconds (vs ~0.1s for Node)
 * This is the main tradeoff — startup cost is paid ONCE for
 * long-running services. For serverless/lambda, use Spring Native.
 * ─────────────────────────────────────────────────────────────────────
 */
@SpringBootApplication
@EnableCaching    // Activates @Cacheable, @CacheEvict, @CachePut annotations
@EnableAsync      // Activates @Async (non-blocking method execution)
@EnableScheduling // Activates @Scheduled (cron jobs, fixed-rate tasks)
public class EcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
        /*
         * This one line triggers the ENTIRE startup process described above.
         * The JVM never exits after this — Tomcat keeps running.
         * To stop: Ctrl+C (sends SIGTERM, Spring shuts down gracefully)
         *
         * Graceful shutdown means:
         *   - Finish in-flight requests (up to 30s)
         *   - Close DB connections cleanly
         *   - Flush caches
         * Configure in application.yml: server.shutdown=graceful
         */
    }
}
