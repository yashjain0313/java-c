package com.company.ecommerce.domain.order.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

/**
 * Place a new order request.
 *
 * Mongoose equivalent:
 *   const placeOrderSchema = Joi.object({
 *     items:           Joi.array().min(1).required(),
 *     shippingAddress: Joi.string().required(),
 *     paymentMethod:   Joi.string().valid('CREDIT_CARD','PAYPAL','COD').required(),
 *     notes:           Joi.string().optional()
 *   });
 */
@Data
public class PlaceOrderRequest {

    @NotEmpty(message = "Order must have at least one item")
    @Size(max = 50, message = "Cannot order more than 50 different products at once")
    private List<OrderItemRequest> items;

    @NotBlank(message = "Shipping address is required")
    @Size(max = 500)
    private String shippingAddress;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    @Size(max = 500)
    private String notes;

    @Data
    public static class OrderItemRequest {
        @NotBlank(message = "Product ID is required")
        private String productId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 99, message = "Cannot order more than 99 of a single product")
        private Integer quantity;
    }
}
