package com.company.ecommerce.domain.product.controller;

import com.company.ecommerce.common.response.ApiResponse;
import com.company.ecommerce.common.response.PageResponse;
import com.company.ecommerce.domain.product.dto.request.CreateProductRequest;
import com.company.ecommerce.domain.product.dto.response.ProductResponse;
import com.company.ecommerce.domain.product.service.ProductService;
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

import java.math.BigDecimal;

/**
 * Product endpoints.
 *
 * GET  /api/v1/products         → public (browse catalogue)
 * GET  /api/v1/products/{id}    → public
 * POST /api/v1/products         → authenticated (any user can list a product)
 * PUT  /api/v1/products/{id}    → seller or admin
 * DELETE /api/v1/products/{id}  → seller or admin
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Products", description = "Product catalogue endpoints")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Browse products with optional filters")
    public ApiResponse<PageResponse<ProductResponse>> getProducts(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(defaultValue = "0")         int page,
        @RequestParam(defaultValue = "20")        int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc")      String sortDir
    ) {
        var sort     = sortDir.equalsIgnoreCase("asc")
            ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        var pageable = PageRequest.of(page, size, sort);

        return ApiResponse.success(
            PageResponse.from(
                productService.getAvailableProducts(category, minPrice, maxPrice, pageable)
            )
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    public ApiResponse<ProductResponse> getProductById(@PathVariable String id) {
        return ApiResponse.success(productService.getProductById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Create a new product listing",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ApiResponse<ProductResponse> createProduct(
        @Valid @RequestBody CreateProductRequest request,
        @AuthenticationPrincipal User currentUser
        /*
         * @AuthenticationPrincipal — Spring injects the logged-in User directly.
         * Same as: SecurityContextHolder.getContext().getAuthentication().getPrincipal()
         *
         * Express equivalent: req.user  (set by your JWT middleware)
         */
    ) {
        return ApiResponse.success("Product created",
            productService.createProduct(request, currentUser.getId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Update product (Admin only)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ApiResponse<ProductResponse> updateProduct(
        @PathVariable String id,
        @Valid @RequestBody CreateProductRequest request
    ) {
        return ApiResponse.success("Product updated", productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Deactivate product (Admin only, soft delete)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public void deactivateProduct(@PathVariable String id) {
        productService.deactivateProduct(id);
    }
}
