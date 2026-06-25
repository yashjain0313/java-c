package com.company.ecommerce.common.constants;

/**
 * Application-wide constants.
 *
 * MERN equivalent: constants/index.js
 *   export const DEFAULT_PAGE_SIZE = 20;
 *   export const CACHE_TTL = 3600;
 *
 * Java: final class with private constructor = utility class (not instantiable).
 * This is the Java pattern for "namespace" or "module" of constants.
 *
 * All constants are: public static final
 *   public  → accessible everywhere
 *   static  → belong to the class, not instances
 *   final   → immutable (can't be reassigned)
 */
public final class AppConstants {

    private AppConstants() {
        throw new UnsupportedOperationException("Utility class — do not instantiate");
    }

    // ─── API ROUTES ───────────────────────────────────────────────────
    public static final String API_V1         = "/api/v1";
    public static final String AUTH_PATH      = API_V1 + "/auth";
    public static final String USERS_PATH     = API_V1 + "/users";
    public static final String PRODUCTS_PATH  = API_V1 + "/products";
    public static final String ORDERS_PATH    = API_V1 + "/orders";

    // ─── PAGINATION ───────────────────────────────────────────────────
    public static final int    DEFAULT_PAGE      = 0;    // 0-based (Spring standard)
    public static final int    DEFAULT_PAGE_SIZE = 20;
    public static final int    MAX_PAGE_SIZE     = 100;
    public static final String DEFAULT_SORT_BY   = "createdAt";
    public static final String DEFAULT_SORT_DIR  = "desc";

    // ─── CACHE KEY PREFIXES ───────────────────────────────────────────
    public static final String CACHE_USERS    = "users";
    public static final String CACHE_PRODUCTS = "products";
    public static final String CACHE_ORDERS   = "orders";
    public static final long   CACHE_TTL_SEC  = 3600L;   // 1 hour

    // ─── SECURITY ─────────────────────────────────────────────────────
    public static final String AUTH_HEADER        = "Authorization";
    public static final String TOKEN_TYPE         = "Bearer";
    public static final String TOKEN_PREFIX       = "Bearer ";

    // ─── ROLES ────────────────────────────────────────────────────────
    public static final String ROLE_USER      = "ROLE_USER";
    public static final String ROLE_ADMIN     = "ROLE_ADMIN";
    public static final String ROLE_MODERATOR = "ROLE_MODERATOR";
}
