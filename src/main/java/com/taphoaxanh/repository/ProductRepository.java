package com.taphoaxanh.repository;

import com.taphoaxanh.model.Product;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByActiveTrueAndFeaturedTrueOrderByIdAsc();

    List<Product> findByActiveTrueAndCategoryIdAndIdNot(Long categoryId, Long excludeId);

    long countByCategoryId(Long categoryId);

    List<Product> findByActiveTrueAndStockLessThanEqualOrderByStockAsc(int threshold);

    long countByActiveTrueAndStockLessThanEqual(int threshold);

    Optional<Product> findBySlug(String slug);

    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR (p.nameNormalized IS NOT NULL AND p.nameNormalized LIKE CONCAT('%', :normalizedKeyword, '%')))
            """)
    List<Product> searchActiveProducts(@Param("keyword") String keyword,
                                       @Param("normalizedKeyword") String normalizedKeyword,
                                       @Param("categoryId") Long categoryId,
                                       Sort sort);

    @Query("""
            SELECT p FROM Product p
            WHERE (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR (p.nameNormalized IS NOT NULL AND p.nameNormalized LIKE CONCAT('%', :normalizedKeyword, '%')))
            """)
    List<Product> searchAllProducts(@Param("keyword") String keyword,
                                    @Param("normalizedKeyword") String normalizedKeyword,
                                    @Param("categoryId") Long categoryId,
                                    Sort sort);

    /**
     * Atomic conditional stock decrement to prevent overselling under concurrent checkouts.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock - :qty WHERE p.id = :id AND p.active = true AND p.stock >= :qty")
    int decrementStockIfAvailable(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock + :qty WHERE p.id = :id")
    int incrementStock(@Param("id") Long id, @Param("qty") int qty);
}
