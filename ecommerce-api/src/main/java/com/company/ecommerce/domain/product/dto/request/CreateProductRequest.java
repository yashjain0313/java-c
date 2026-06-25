package com.company.ecommerce.domain.product.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 200)
    private String name;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Price format: max 10 digits, 2 decimals")
    private BigDecimal price;
    /*
     * @DecimalMin: validates BigDecimal minimum value
     * @Digits:     validates decimal format (10 digits before decimal, 2 after)
     * These are Bean Validation annotations specifically for BigDecimal.
     * @Min doesn't work on BigDecimal — use @DecimalMin instead.
     */

    @NotNull(message = "Stock is required")
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    @NotBlank(message = "Category is required")
    @Size(max = 50)
    private String category;

    @NotBlank(message = "SKU is required")
    @Size(max = 100)
    private String sku;
}
