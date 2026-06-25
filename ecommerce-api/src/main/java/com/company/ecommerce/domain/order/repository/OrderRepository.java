package com.company.ecommerce.domain.order.repository;

import com.company.ecommerce.domain.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    /**
     * Find all orders for a user — paginated.
     * SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC
     * Mongoose: Order.find({ user: userId }).sort({ createdAt: -1 }).skip().limit()
     */
    Page<Order> findByUserId(String userId, Pageable pageable);

    /**
     * Find a specific order for a specific user.
     * Security check: users can only view their OWN orders.
     * Mongoose: Order.findOne({ _id: id, user: userId })
     */
    Optional<Order> findByIdAndUserId(String id, String userId);

    /**
     * Admin: count orders by status (for dashboard).
     * Named query auto-generation from method name:
     * countBy + Status = SELECT COUNT(*) FROM orders WHERE status = ?
     */
    long countByStatus(Order.OrderStatus status);

    /**
     * JOIN FETCH — loads order + items in ONE SQL query.
     * Without this, accessing order.getItems() triggers a second query (N+1).
     *
     * Use this method when you need order items in the response.
     * Use findById() when you only need order metadata.
     */
    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.items i
        WHERE o.id = :id
        """)
    Optional<Order> findByIdWithItems(@Param("id") String id);
}
