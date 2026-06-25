package com.company.ecommerce.domain.order.entity;

import com.company.ecommerce.domain.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ORDER LINE ITEM — links an Order to a Product
 *
 * This is the "junction" entity for Order ↔ Product.
 * Think of it like an invoice line: "2x iPhone @ $999 = $1998"
 *
 * IMPORTANT: unitPrice is a SNAPSHOT of price at time of purchase.
 * If the product's price changes later, this historical price is preserved.
 * Always snapshot price (and product name) in order items!
 *
 * Mongoose embedded doc equivalent:
 *   items: [{
 *     product: ObjectId,
 *     quantity: Number,
 *     unitPrice: Number,  // snapshot!
 *     productName: String // snapshot!
 *   }]
 */
@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    /*
     * Many items → one order (this item belongs to this order)
     * The "order_id" FK column is in order_items table.
     * This is the "owning" side of the bidirectional relationship.
     */

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    // Many items → one product (same product can be in many orders)

    // Snapshot of product name at time of purchase
    @Column(name = "product_name_snapshot", nullable = false, length = 200)
    private String productNameSnapshot;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;
    // Snapshot of price at time of purchase — NOT product.price!

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // ─── COMPUTED METHOD ──────────────────────────────────────────────

    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
        // BigDecimal arithmetic: always use .multiply(), .add(), .subtract()
        // Never use * + - operators on BigDecimal — those don't work
    }
}
