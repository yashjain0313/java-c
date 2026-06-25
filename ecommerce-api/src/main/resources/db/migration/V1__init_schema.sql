-- ═══════════════════════════════════════════════════════════════════
-- FLYWAY MIGRATION V1 — Initial Schema
-- ═══════════════════════════════════════════════════════════════════
-- File naming: V{version}__{description}.sql  (TWO underscores!)
-- Version must be unique and sequential: V1, V2, V3...
--
-- FLYWAY RULES (burned into muscle memory):
--   1. NEVER change a migration file after it has run in ANY environment
--      Flyway checksums each file — any change → startup FAILURE
--   2. For changes: CREATE a new migration (V2__add_column.sql)
--   3. Never use CREATE TABLE — use CREATE TABLE IF NOT EXISTS
--   4. Always include rollback considerations (Flyway community = no auto rollback)
--
-- MERN equivalent: There's no native migration in Mongoose.
-- You'd use: npm install db-migrate OR knex migrations OR mongrator
-- SQL migrations are standard — every serious backend uses them.
-- ═══════════════════════════════════════════════════════════════════

-- Enable UUID extension for uuid_generate_v4() function
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ══════════════════════════════════════════════════════════════════
-- TABLE: users
-- ══════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS users (
    id                VARCHAR(36)   PRIMARY KEY DEFAULT uuid_generate_v4()::text,
    username          VARCHAR(50)   NOT NULL,
    email             VARCHAR(100)  NOT NULL,
    password          VARCHAR(255)  NOT NULL,  -- BCrypt hash (always 60 chars)
    role              VARCHAR(20)   NOT NULL DEFAULT 'USER',
    is_active         BOOLEAN       NOT NULL DEFAULT TRUE,
    is_email_verified BOOLEAN       NOT NULL DEFAULT FALSE,
    first_name        VARCHAR(50),
    last_name         VARCHAR(50),
    created_at        TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP     NOT NULL DEFAULT NOW(),

    CONSTRAINT users_role_check
        CHECK (role IN ('USER', 'ADMIN', 'MODERATOR'))
);

-- Indexes — critical for query performance
-- Mongoose: userSchema.index({ email: 1 }, { unique: true })
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email    ON users(email);
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_role            ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_active          ON users(is_active) WHERE is_active = true;
-- Partial index: only indexes active users — smaller, faster for common queries

-- ══════════════════════════════════════════════════════════════════
-- TABLE: products
-- ══════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS products (
    id           VARCHAR(36)     PRIMARY KEY DEFAULT uuid_generate_v4()::text,
    name         VARCHAR(200)    NOT NULL,
    description  TEXT,
    price        DECIMAL(12, 2)  NOT NULL,
    stock        INTEGER         NOT NULL DEFAULT 0,
    category     VARCHAR(50)     NOT NULL,
    sku          VARCHAR(100)    NOT NULL,
    is_active    BOOLEAN         NOT NULL DEFAULT TRUE,
    seller_id    VARCHAR(36)     REFERENCES users(id) ON DELETE SET NULL,
    created_at   TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT products_price_positive CHECK (price >= 0),
    CONSTRAINT products_stock_non_negative CHECK (stock >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_products_sku      ON products(sku);
CREATE INDEX IF NOT EXISTS idx_products_category        ON products(category);
CREATE INDEX IF NOT EXISTS idx_products_seller_id       ON products(seller_id);
CREATE INDEX IF NOT EXISTS idx_products_price           ON products(price);
CREATE INDEX IF NOT EXISTS idx_products_active_category ON products(category, is_active);
-- Composite index for common query: WHERE category = ? AND is_active = true

-- Full-text search index (PostgreSQL feature — like MongoDB text index)
-- Allows: WHERE to_tsvector('english', name || ' ' || description) @@ to_tsquery('laptop')
CREATE INDEX IF NOT EXISTS idx_products_fts
    ON products USING GIN(
        to_tsvector('english', name || ' ' || COALESCE(description, ''))
    );

-- ══════════════════════════════════════════════════════════════════
-- TABLE: orders
-- ══════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS orders (
    id               VARCHAR(36)    PRIMARY KEY DEFAULT uuid_generate_v4()::text,
    user_id          VARCHAR(36)    NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    -- ON DELETE RESTRICT: can't delete a user who has orders
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    total_amount     DECIMAL(12, 2) NOT NULL DEFAULT 0,
    shipping_address TEXT,
    payment_method   VARCHAR(50),
    payment_status   VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    notes            TEXT,
    created_at       TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT orders_status_check
        CHECK (status IN ('PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED','CANCELLED','REFUNDED')),
    CONSTRAINT orders_payment_status_check
        CHECK (payment_status IN ('PENDING','PAID','FAILED','REFUNDED')),
    CONSTRAINT orders_total_non_negative CHECK (total_amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_orders_user_id    ON orders(user_id);
CREATE INDEX IF NOT EXISTS idx_orders_status     ON orders(status);
CREATE INDEX IF NOT EXISTS idx_orders_created_at ON orders(created_at DESC);
-- DESC index for "most recent orders first" queries

-- ══════════════════════════════════════════════════════════════════
-- TABLE: order_items
-- ══════════════════════════════════════════════════════════════════
CREATE TABLE IF NOT EXISTS order_items (
    id                      VARCHAR(36)    PRIMARY KEY DEFAULT uuid_generate_v4()::text,
    order_id                VARCHAR(36)    NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    -- ON DELETE CASCADE: when order is deleted, all its items are deleted too
    product_id              VARCHAR(36)    NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    -- ON DELETE RESTRICT: can't delete a product that has orders (audit trail)
    product_name_snapshot   VARCHAR(200)   NOT NULL,  -- snapshot at time of purchase!
    quantity                INTEGER        NOT NULL,
    unit_price              DECIMAL(12, 2) NOT NULL,  -- snapshot at time of purchase!
    created_at              TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT order_items_quantity_positive CHECK (quantity > 0),
    CONSTRAINT order_items_price_non_negative CHECK (unit_price >= 0)
);

CREATE INDEX IF NOT EXISTS idx_order_items_order_id   ON order_items(order_id);
CREATE INDEX IF NOT EXISTS idx_order_items_product_id ON order_items(product_id);

-- ══════════════════════════════════════════════════════════════════
-- TRIGGERS: Auto-update updated_at
-- Like Mongoose's { timestamps: true } but explicit
-- ══════════════════════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Apply trigger to each table
CREATE TRIGGER trigger_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trigger_products_updated_at
    BEFORE UPDATE ON products
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trigger_orders_updated_at
    BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ══════════════════════════════════════════════════════════════════
-- SEED DATA: Admin user for initial access
-- Password: Admin@12345 (BCrypt hash — cost factor 12)
-- ══════════════════════════════════════════════════════════════════
INSERT INTO users (id, username, email, password, role, is_active, is_email_verified)
VALUES (
    uuid_generate_v4()::text,
    'admin',
    'admin@ecommerce.com',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewdBPj6hsxq/EPXK',
    'ADMIN',
    TRUE,
    TRUE
) ON CONFLICT (email) DO NOTHING;
-- ON CONFLICT DO NOTHING: idempotent — safe to run multiple times
