package com.company.ecommerce.domain.order.service;

import com.company.ecommerce.domain.order.dto.request.PlaceOrderRequest;
import com.company.ecommerce.domain.order.dto.response.OrderResponse;
import com.company.ecommerce.domain.order.entity.Order;
import com.company.ecommerce.domain.order.entity.OrderItem;
import com.company.ecommerce.domain.order.repository.OrderRepository;
import com.company.ecommerce.domain.product.entity.Product;
import com.company.ecommerce.domain.product.exception.ProductNotFoundException;
import com.company.ecommerce.domain.product.repository.ProductRepository;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  ORDER SERVICE — Demonstrates @Transactional in real multi-step   ║
 * ║  DB operations (atomic place-order logic)                         ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository   orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository    userRepository;

    // ─── PLACE ORDER ──────────────────────────────────────────────────

    @Override
    @Transactional
    /*
     * THE KEY TRANSACTION SCENARIO:
     *
     * placeOrder() does multiple DB writes:
     *   1. Validate stock for each product
     *   2. Decrement stock for each product
     *   3. Create order + order items
     *
     * If step 3 fails (e.g., DB constraint), steps 1 & 2 ROLLBACK.
     * Without @Transactional, you'd have decremented stock with no order = bug!
     *
     * This is the real-world case where transactions save you.
     *
     * Mongoose equivalent (manual transaction):
     *   const session = await mongoose.startSession();
     *   try {
     *     session.startTransaction();
     *     for (const item of items) {
     *       await Product.findByIdAndUpdate(item.productId,
     *         { $inc: { stock: -item.quantity } }, { session });
     *     }
     *     await Order.create([orderData], { session });
     *     await session.commitTransaction();
     *   } catch (err) {
     *     await session.abortTransaction();
     *     throw err;
     *   } finally {
     *     session.endSession();
     *   }
     *
     * Java: @Transactional does all that automatically.
     */
    public OrderResponse placeOrder(PlaceOrderRequest request, String userId) {
        User buyer = userRepository.getReferenceById(userId);

        // Build order shell
        Order order = Order.builder()
            .user(buyer)
            .shippingAddress(request.getShippingAddress())
            .paymentMethod(request.getPaymentMethod())
            .notes(request.getNotes())
            .build();

        // Process each item
        for (PlaceOrderRequest.OrderItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(
                    "Product not found: " + itemReq.getProductId()));

            // Stock check
            if (!product.isActive()) {
                throw new IllegalArgumentException(
                    "Product is no longer available: " + product.getName());
            }
            if (product.getStock() < itemReq.getQuantity()) {
                throw new IllegalArgumentException(
                    "Insufficient stock for '" + product.getName() +
                    "'. Available: " + product.getStock() +
                    ", Requested: " + itemReq.getQuantity());
            }

            // Decrement stock (within same transaction — ACID!)
            product.setStock(product.getStock() - itemReq.getQuantity());
            productRepository.save(product);

            // Build order item — SNAPSHOT price & name now
            OrderItem item = OrderItem.builder()
                .product(product)
                .productNameSnapshot(product.getName())   // snapshot!
                .quantity(itemReq.getQuantity())
                .unitPrice(product.getPrice())            // snapshot!
                .createdAt(LocalDateTime.now())
                .build();

            order.addItem(item);  // also sets item.order = order (bidirectional)
        }

        order.calculateTotal();   // sum all item prices
        Order saved = orderRepository.save(order);
        // CascadeType.ALL: saves order + all items in one save() call

        log.info("Order placed: {} by user: {} total: {}",
            saved.getId(), userId, saved.getTotalAmount());

        return toResponse(saved);
    }

    // ─── READ ──────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(String id, String userId) {
        /*
         * findByIdWithItems uses JOIN FETCH — loads order + items in 1 query.
         * Then we verify the order belongs to this user (security check).
         * Admin bypasses userId check (handled at controller level with @PreAuthorize).
         */
        Order order = orderRepository.findByIdWithItems(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        // Non-admin users can only see their own orders
        if (userId != null && !order.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Access denied to order: " + id);
        }
        return toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getUserOrders(String userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable).map(this::toResponse);
    }

    // ─── STATUS UPDATE ─────────────────────────────────────────────────

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(String id, Order.OrderStatus status) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));
        order.setStatus(status);
        return toResponse(orderRepository.save(order));
    }

    // ─── CANCEL ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void cancelOrder(String id, String userId) {
        Order order = orderRepository.findByIdWithItems(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!order.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied");
        }
        if (order.getStatus() != Order.OrderStatus.PENDING
            && order.getStatus() != Order.OrderStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                "Cannot cancel order in status: " + order.getStatus());
        }

        // Restore stock — all within the same transaction
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        orderRepository.save(order);
        log.info("Order cancelled: {}", id);
    }

    // ─── PRIVATE MAPPER ────────────────────────────────────────────────

    private OrderResponse toResponse(Order o) {
        List<OrderResponse.OrderItemResponse> itemResponses = o.getItems().stream()
            .map(item -> OrderResponse.OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProduct() != null ? item.getProduct().getId() : null)
                .productName(item.getProductNameSnapshot())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .build())
            .toList();
        /*
         * .toList() — Java 16+ immutable list collector.
         * Previously: .collect(Collectors.toList())
         * Like: items.map(item => ({...})) in JS
         */

        return OrderResponse.builder()
            .id(o.getId())
            .userId(o.getUser().getId())
            .status(o.getStatus())
            .paymentStatus(o.getPaymentStatus())
            .totalAmount(o.getTotalAmount())
            .shippingAddress(o.getShippingAddress())
            .paymentMethod(o.getPaymentMethod())
            .notes(o.getNotes())
            .items(itemResponses)
            .createdAt(o.getCreatedAt())
            .updatedAt(o.getUpdatedAt())
            .build();
    }
}
