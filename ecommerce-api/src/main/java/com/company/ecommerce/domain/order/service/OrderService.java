package com.company.ecommerce.domain.order.service;

import com.company.ecommerce.domain.order.dto.request.PlaceOrderRequest;
import com.company.ecommerce.domain.order.dto.response.OrderResponse;
import com.company.ecommerce.domain.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderResponse placeOrder(PlaceOrderRequest request, String userId);
    OrderResponse getOrderById(String id, String userId);
    Page<OrderResponse> getUserOrders(String userId, Pageable pageable);
    Page<OrderResponse> getAllOrders(Pageable pageable);
    OrderResponse updateOrderStatus(String id, Order.OrderStatus status);
    void cancelOrder(String id, String userId);
}
