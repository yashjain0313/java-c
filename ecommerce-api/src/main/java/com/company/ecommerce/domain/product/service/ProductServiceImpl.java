package com.company.ecommerce.domain.product.service;

import com.company.ecommerce.domain.product.dto.request.CreateProductRequest;
import com.company.ecommerce.domain.product.dto.response.ProductResponse;
import com.company.ecommerce.domain.product.entity.Product;
import com.company.ecommerce.domain.product.exception.ProductNotFoundException;
import com.company.ecommerce.domain.product.repository.ProductRepository;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final UserRepository    userRepository;

    // ─── CREATE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public ProductResponse createProduct(CreateProductRequest request, String sellerId) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new IllegalArgumentException("SKU already exists: " + request.getSku());
        }

        /*
         * Load seller reference — we only need the ID for the FK.
         * Using getById() returns a "proxy" — Hibernate does NOT hit the DB
         * unless you access a non-ID field. We only need to set the FK.
         *
         * Mongoose: product.seller = sellerId  (store ObjectId directly)
         * JPA:      product.setSeller(userProxy) (the proxy holds the ID)
         */
        User sellerRef = userRepository.getReferenceById(sellerId);

        Product product = Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice())
            .stock(request.getStock())
            .category(request.getCategory().toLowerCase().trim())
            .sku(request.getSku().toUpperCase().trim())
            .seller(sellerRef)
            .build();

        Product saved = productRepository.save(product);
        log.info("Product created: {} (SKU: {})", saved.getId(), saved.getSku());
        return toResponse(saved);
    }

    // ─── READ ──────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProductById(String id) {
        return productRepository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
        /*
         * .map(this::toResponse) — if Optional has a value, transform it.
         * Cleaner than: Optional.get() + separate map call.
         * JavaScript: product ? toResponse(product) : throw new Error(...)
         */
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductBySku(String sku) {
        return productRepository.findBySku(sku.toUpperCase())
            .map(this::toResponse)
            .orElseThrow(() -> new ProductNotFoundException("Product not found with SKU: " + sku));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAvailableProducts(
        String category,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Pageable pageable
    ) {
        return productRepository
            .findAvailableProducts(category, minPrice, maxPrice, pageable)
            .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(this::toResponse);
    }

    // ─── UPDATE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    @CachePut(value = "products", key = "#id")
    public ProductResponse updateProduct(String id, CreateProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));

        // SKU uniqueness check only if SKU is being changed
        if (!product.getSku().equals(request.getSku().toUpperCase())
            && productRepository.existsBySku(request.getSku())) {
            throw new IllegalArgumentException("SKU already in use: " + request.getSku());
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategory(request.getCategory().toLowerCase().trim());
        product.setSku(request.getSku().toUpperCase().trim());

        // @Transactional dirty checking — Hibernate detects changes and UPDATEs automatically.
        // Explicit save() is fine too — idempotent.
        return toResponse(productRepository.save(product));
    }

    // ─── DELETE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void deactivateProduct(String id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
        product.setActive(false);
        productRepository.save(product);
        log.info("Product deactivated: {}", id);
    }

    // ─── PRIVATE MAPPER ───────────────────────────────────────────────

    private ProductResponse toResponse(Product p) {
        /*
         * Inline mapping for simplicity. In larger teams, extract to ProductMapper.java
         * using the same pattern as UserMapper. For now this is clean enough.
         *
         * IMPORTANT: p.getSeller() is a LAZY proxy.
         * Accessing p.getSeller().getId() is SAFE — Hibernate stores the ID on the proxy.
         * Accessing p.getSeller().getUsername() would trigger a SELECT — be careful.
         * Here we intentionally load sellerUsername to show it's possible inside @Transactional.
         */
        return ProductResponse.builder()
            .id(p.getId())
            .name(p.getName())
            .description(p.getDescription())
            .price(p.getPrice())
            .stock(p.getStock())
            .category(p.getCategory())
            .sku(p.getSku())
            .active(p.isActive())
            .sellerId(p.getSeller() != null ? p.getSeller().getId() : null)
            .sellerUsername(p.getSeller() != null ? p.getSeller().getUsername() : null)
            .createdAt(p.getCreatedAt())
            .updatedAt(p.getUpdatedAt())
            .build();
    }
}
