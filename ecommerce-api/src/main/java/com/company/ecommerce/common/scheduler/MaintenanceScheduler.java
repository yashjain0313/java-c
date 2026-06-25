package com.company.ecommerce.common.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  @SCHEDULED — Cron Jobs & Recurring Tasks                         ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: node-cron or setInterval for recurring tasks
 *
 *   // Node.js with node-cron:
 *   const cron = require('node-cron');
 *   cron.schedule('0 2 * * *', async () => {
 *     // runs every day at 2 AM
 *     await cleanUpExpiredSessions();
 *   });
 *
 *   // Or with setInterval (less precise):
 *   setInterval(async () => {
 *     await checkInventoryLevels();
 *   }, 60 * 60 * 1000); // every hour
 *
 * Spring: enabled by @EnableScheduling in EcommerceApplication.java
 * Any @Component with @Scheduled methods becomes a scheduled task.
 * Zero config — just annotate the method.
 *
 * ─────────────────────────────────────────────────────────────────────
 * CRON EXPRESSION FORMAT (same in Java and Node.js):
 *
 *   @Scheduled(cron = "0 0 2 * * *")
 *                      │ │ │ │ │ │
 *                      │ │ │ │ │ └─ Day of week (0-7, 0/7=Sun, or MON-SUN)
 *                      │ │ │ │ └─── Month (1-12 or JAN-DEC)
 *                      │ │ │ └───── Day of month (1-31)
 *                      │ │ └─────── Hour (0-23)
 *                      │ └───────── Minute (0-59)
 *                      └─────────── Second (0-59)  ← Java has 6 fields! Node has 5.
 *
 *   Common patterns:
 *   "0 0 * * * *"         = every hour (at :00:00)
 *   "0 */30 * * * *"      = every 30 minutes
 *   "0 0 2 * * *"         = every day at 2:00 AM
 *   "0 0 0 * * MON"       = every Monday midnight
 *   "0 0 0 1 * *"         = first day of every month
 *   "0 0 9-17 * * MON-FRI"= every hour from 9AM-5PM on weekdays
 * ─────────────────────────────────────────────────────────────────────
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class MaintenanceScheduler {

    // ─── TASK 1: Daily Maintenance (every day at 2 AM) ────────────────

    @Scheduled(cron = "0 0 2 * * *")
    public void dailyMaintenance() {
        log.info("[SCHEDULER] Starting daily maintenance at: {}", java.time.LocalDateTime.now());
        // In production:
        // - purgeExpiredTokens();
        // - archiveOldOrders();
        // - generateDailyReports();
        log.info("[SCHEDULER] Daily maintenance complete.");
    }

    // ─── TASK 2: Fixed Rate — run every N milliseconds ────────────────

    @Scheduled(fixedRate = 300_000)  // every 5 minutes
    public void checkLowStockProducts() {
        /*
         * fixedRate: runs every N ms, measured from the START of last execution.
         * If task takes 2min and rate is 5min → next run at 5min mark (not 7min).
         *
         * fixedDelay: N ms AFTER the task ENDS.
         * If task takes 2min and delay is 5min → next run at 7min mark.
         *
         * When to use which:
         *   fixedRate:  polling at regular intervals (heartbeat checks, metrics scraping)
         *   fixedDelay: give the system breathing room after each run (batch processing)
         *
         * Node.js:
         *   setInterval(checkLowStock, 5 * 60 * 1000);   // fixedRate equivalent
         *   // But doesn't wait for completion! node-cron handles this better.
         */
        log.debug("[SCHEDULER] Checking low stock products...");
        // In production: query products WHERE stock < threshold, send alerts
    }

    // ─── TASK 3: Fixed Delay — N ms after last task FINISHES ─────────

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void syncExternalInventory() {
        /*
         * initialDelay: wait this long before the FIRST execution.
         * Here: wait 30s after app startup, then run, then wait 60s, repeat.
         *
         * WHY initialDelay?
         * If the task hits an external API, you don't want it firing
         * IMMEDIATELY at startup while the app is still warming up.
         * Give the app 30s to fully initialize first.
         *
         * Node.js equivalent: setTimeout then setInterval:
         *   setTimeout(() => {
         *     setInterval(syncExternalInventory, 60000);
         *   }, 30000);
         */
        log.debug("[SCHEDULER] Syncing external inventory...");
    }

    // ─── TASK 4: Dynamic interval from config ─────────────────────────

    @Scheduled(fixedRateString = "${app.scheduler.metrics-interval-ms:60000}")
    public void collectApplicationMetrics() {
        /*
         * fixedRateString: read the interval from application.yml (or env var).
         * Default: 60000ms if not configured.
         *
         * In application.yml:
         *   app:
         *     scheduler:
         *       metrics-interval-ms: 30000  # 30 seconds in prod
         *
         * This is better than hardcoding — change interval without redeploying!
         * Node.js equivalent: setInterval(fn, parseInt(process.env.INTERVAL || '60000'))
         */
        log.debug("[SCHEDULER] Collecting metrics...");
    }
}
