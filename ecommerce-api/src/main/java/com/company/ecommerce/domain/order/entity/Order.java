package com.company.ecommerce.domain.order.entity;

import com.company.ecommerce.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  ORDER ENTITY — Demonstrates @OneToMany Relationship              ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT:
 *
 *   // Mongoose with embedded documents:
 *   const orderSchema = new Schema({
 *     user:           { type: ObjectId, ref: 'User', required: true },
 *     items:          [orderItemSchema],   // embedded
 *     status:         { type: String, enum: [...], default: 'PENDING' },
 *     totalAmount:    Number,
 *     paymentStatus:  String
 *   }, { timestamps: true });
 *
 * In JPA, "embedded" documents are actually separate tables linked by FK.
 * order_items has a foreign key → orders.id
 *
 * This demonstrates BIDIRECTIONAL @OneToMany relationship:
 *   Order → List<OrderItem>  (@OneToMany)
 *   OrderItem → Order        (@ManyToOne)
 * ─────────────────────────────────────────────────────────────────────
 */
@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    // Many orders → one user  (a user can have many orders)

    @OneToMany(
        mappedBy = "order",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();
    /*
     * @OneToMany: one order → many order items
     *
     * mappedBy = "order": the ORDER_ITEMS table has the FK (order_id),
     * not the orders table. "order" = field name in OrderItem class.
     *
     * cascade = CascadeType.ALL:
     *   When you save/update/delete an Order → cascade to its OrderItems
     *   save(order) → also saves all order.items
     *   delete(order) → also deletes all order.items
     *   Mongoose equivalent: parent.save() saves embedded docs automatically
     *
     * orphanRemoval = true:
     *   If you remove an item from the list: order.getItems().remove(item)
     *   → JPA automatically DELETEs that item from DB
     *   Without this: removing from list just breaks the association (FK = null)
     *
     * fetch = LAZY: don't load items unless accessed — prevents N+1
     */

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "shipping_address", columnDefinition = "TEXT")
    private String shippingAddress;

    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ─── HELPER METHODS ───────────────────────────────────────────────

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
        /*
         * BIDIRECTIONAL RELATIONSHIP MANAGEMENT:
         * When you add an item to the order, you MUST also set the back-reference.
         * Both sides must know about each other.
         *
         * Without item.setOrder(this):
         *   item.order = null  ← order_id column would be NULL in DB!
         *
         * This is a common JPA mistake. Always update BOTH sides.
         * Mongoose embedded docs don't have this issue.
         */
    }

    public void calculateTotal() {
        this.totalAmount = items.stream()
            .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        /*
         * STREAMS API — Java's functional programming (like Array methods in JS):
         *
         *   items.stream()                    ← create a stream (like [].entries())
         *   .map(item -> item.price * qty)    ← transform each item (like .map())
         *   .reduce(0, (sum, price) -> sum + price)  ← fold to single value (like .reduce())
         *
         * JavaScript equivalent:
         *   const total = items.reduce((sum, item) =>
         *     sum + item.unitPrice * item.quantity, 0);
         *
         * Method reference: BigDecimal::add = (a, b) -> a.add(b)
         * BigDecimal.ZERO = the identity element for addition (like 0 in JS reduce)
         */
    }

    // ─── STATUS ENUMS ─────────────────────────────────────────────────

    public enum OrderStatus {
        PENDING,    // just placed
        CONFIRMED,  // payment received
        PROCESSING, // being packed
        SHIPPED,    // on the way
        DELIVERED,  // received
        CANCELLED,
        REFUNDED
    }

    public enum PaymentStatus {
        PENDING,
        PAID,
        FAILED,
        REFUNDED
    }
}
