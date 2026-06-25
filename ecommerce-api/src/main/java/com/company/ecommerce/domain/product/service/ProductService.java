package com.company.ecommerce.domain.product.service;

import com.company.ecommerce.domain.product.dto.request.CreateProductRequest;
import com.company.ecommerce.domain.product.dto.response.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

/**
 * Product Service Interface — the contract for all product business logic.
 *
 * MERN equivalent: services/productService.js exports
 */
public interface ProductService {

    ProductResponse createProduct(CreateProductRequest request, String sellerId);

    ProductResponse getProductById(String id);

    ProductResponse getProductBySku(String sku);

    Page<ProductResponse> getAvailableProducts(
        String category,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Pageable pageable
    );

    Page<ProductResponse> getAllProducts(Pageable pageable);

    ProductResponse updateProduct(String id, CreateProductRequest request);

    void deactivateProduct(String id);
}
