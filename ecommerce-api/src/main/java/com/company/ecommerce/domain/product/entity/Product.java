package com.company.ecommerce.domain.product.entity;

import com.company.ecommerce.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  PRODUCT ENTITY — Demonstrates Key JPA Concepts                   ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Key concepts illustrated here:
 *   → BigDecimal for money (NEVER double/float)
 *   → @ManyToOne with FetchType.LAZY
 *   → @Enumerated
 *   → Proper DB constraints
 */
@Entity
@Table(
    name = "products",
    indexes = {
        @Index(name = "idx_products_category", columnList = "category"),
        @Index(name = "idx_products_sku",      columnList = "sku", unique = true),
        @Index(name = "idx_products_seller",   columnList = "seller_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;
    // columnDefinition = "TEXT" → unlimited length (vs VARCHAR(n))

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    /*
     * ALWAYS BigDecimal for money. NEVER float or double.
     *
     * WHY? Floating-point math is imprecise:
     *   double:     0.1 + 0.2 = 0.30000000000000004   ← WRONG
     *   BigDecimal: new BigDecimal("0.1").add(new BigDecimal("0.2")) = 0.3  ← CORRECT
     *
     * precision = 12: max 12 total digits (allows up to $9,999,999,999.99)
     * scale = 2:      exactly 2 decimal places
     * SQL type: DECIMAL(12,2)
     *
     * Node.js: use decimal.js library OR store as integer cents (price = 999 = $9.99)
     * Java: BigDecimal is the standard — built into the language.
     */

    @Column(nullable = false)
    @Builder.Default
    private Integer stock = 0;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false, unique = true, length = 100)
    private String sku;
    // SKU = Stock Keeping Unit. Unique product identifier.
    // Like a product's "username" — permanent, never changes.

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    private User seller;
    /*
     * @ManyToOne: Many products → One seller
     * Mongoose equivalent: seller: { type: Schema.Types.ObjectId, ref: 'User' }
     *
     * @JoinColumn(name = "seller_id"): the FK column in products table
     * SQL: products.seller_id REFERENCES users(id)
     *
     * FetchType.LAZY ← CRITICAL:
     *   LAZY:  seller is NOT loaded when you load product
     *          Loaded ONLY when you call product.getSeller()
     *          → SQL: SELECT * FROM products WHERE id = ?  (no JOIN)
     *          → Second SQL if you access seller: SELECT * FROM users WHERE id = ?
     *
     *   EAGER: seller is ALWAYS loaded with every product
     *          → SQL: SELECT * FROM products p JOIN users u ON p.seller_id = u.id
     *          → Even when you don't need seller info!
     *
     * RULE: Always use LAZY for @ManyToOne and @OneToMany.
     * Use EAGER only for @ManyToOne when you ALWAYS need it.
     * Load relations explicitly with @EntityGraph or JOIN FETCH when needed.
     *
     * The N+1 problem:
     *   If you load 100 products with EAGER sellers:
     *   → 1 query for 100 products
     *   → 100 queries for 100 sellers  ← N+1!
     *   With LAZY + JOIN FETCH: → 1 query total
     */

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
