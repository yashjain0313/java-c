package com.company.ecommerce.domain.product.repository;

import com.company.ecommerce.domain.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    Page<Product> findByCategoryAndActiveTrue(String category, Pageable pageable);
    /*
     * Spring reads: findBy + Category + And + ActiveTrue
     * Generates: SELECT * FROM products WHERE category = ? AND is_active = true
     * "ActiveTrue" = where active = true (boolean shorthand in Spring naming)
     */

    @Query("""
        SELECT p FROM Product p
        WHERE p.active = true
        AND p.stock > 0
        AND (:category IS NULL OR p.category = :category)
        AND (:minPrice IS NULL OR p.price >= :minPrice)
        AND (:maxPrice IS NULL OR p.price <= :maxPrice)
        """)
    Page<Product> findAvailableProducts(
        @Param("category") String category,
        @Param("minPrice") BigDecimal minPrice,
        @Param("maxPrice") BigDecimal maxPrice,
        Pageable pageable
    );
    /*
     * DYNAMIC QUERY — optional filters.
     * (:param IS NULL OR field = :param) means:
     *   "If no category provided (null), skip filter. Otherwise apply it."
     *
     * Java 15+ Text Blocks (triple quotes """) = multi-line strings.
     * Like template literals in JS but for Java. No more + concatenation!
     *
     * Mongoose equivalent:
     *   const query = { isActive: true, stock: { $gt: 0 } };
     *   if (category) query.category = category;
     *   if (minPrice || maxPrice) {
     *     query.price = {};
     *     if (minPrice) query.price.$gte = minPrice;
     *     if (maxPrice) query.price.$lte = maxPrice;
     *   }
     *   Product.find(query).skip(...).limit(...)
     */
}
