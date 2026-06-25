package com.company.ecommerce.domain.order.controller;

import com.company.ecommerce.common.response.ApiResponse;
import com.company.ecommerce.common.response.PageResponse;
import com.company.ecommerce.domain.order.dto.request.PlaceOrderRequest;
import com.company.ecommerce.domain.order.dto.response.OrderResponse;
import com.company.ecommerce.domain.order.entity.Order;
import com.company.ecommerce.domain.order.service.OrderService;
import com.company.ecommerce.domain.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders", description = "Order placement and management")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    // ─── MY ORDERS (authenticated user) ──────────────────────────────

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Place a new order")
    public ApiResponse<OrderResponse> placeOrder(
        @Valid @RequestBody PlaceOrderRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        log.info("Placing order for user: {}", currentUser.getId());
        return ApiResponse.success("Order placed", orderService.placeOrder(request, currentUser.getId()));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get my orders")
    public ApiResponse<PageResponse<OrderResponse>> getMyOrders(
        @RequestParam(defaultValue = "0")  int page,
        @RequestParam(defaultValue = "10") int size,
        @AuthenticationPrincipal User currentUser
    ) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ApiResponse.success(
            PageResponse.from(orderService.getUserOrders(currentUser.getId(), pageable))
        );
    }

    @GetMapping("/my/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get one of my orders by ID")
    public ApiResponse<OrderResponse> getMyOrder(
        @PathVariable String id,
        @AuthenticationPrincipal User currentUser
    ) {
        return ApiResponse.success(orderService.getOrderById(id, currentUser.getId()));
    }

    @DeleteMapping("/my/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cancel a pending order")
    public void cancelOrder(
        @PathVariable String id,
        @AuthenticationPrincipal User currentUser
    ) {
        orderService.cancelOrder(id, currentUser.getId());
    }

    // ─── ADMIN ENDPOINTS ──────────────────────────────────────────────

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all orders (Admin only)")
    public ApiResponse<PageResponse<OrderResponse>> getAllOrders(
        @RequestParam(defaultValue = "0")          int page,
        @RequestParam(defaultValue = "20")         int size,
        @RequestParam(defaultValue = "createdAt")  String sortBy,
        @RequestParam(defaultValue = "desc")       String sortDir
    ) {
        var sort     = sortDir.equalsIgnoreCase("asc")
            ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        var pageable = PageRequest.of(page, size, sort);
        return ApiResponse.success(PageResponse.from(orderService.getAllOrders(pageable)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update order status (Admin only)")
    public ApiResponse<OrderResponse> updateOrderStatus(
        @PathVariable String id,
        @RequestParam Order.OrderStatus status
    ) {
        return ApiResponse.success("Order status updated",
            orderService.updateOrderStatus(id, status));
    }
}
