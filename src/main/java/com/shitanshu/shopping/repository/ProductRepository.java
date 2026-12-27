package com.shitanshu.shopping.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.shitanshu.shopping.model.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Integer>, JpaSpecificationExecutor<Product> {

    boolean existsByName(String name);

    List<Product> findTop4ByCategoryAndIdNot(String category, Integer id);

    long countByStockBetween(Integer minStock, Integer maxStock);

    long countByStock(Integer stock);

    Page<Product> findAll(Pageable pageable);

    List<Product> findBySellerIdOrderByIdDesc(Long sellerId);

    Optional<Product> findByIdAndSellerId(Integer id, Long sellerId);

    Page<Product> findByNameContainingIgnoreCase(String name, Pageable pageable);

    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    Page<Product> findByBrandIgnoreCase(String brand, Pageable pageable);

    Page<Product> findByPriceBetween(Double minPrice, Double maxPrice, Pageable pageable);

    Page<Product> findByRatingGreaterThanEqual(Double minRating, Pageable pageable);

    // ==========================================
    // MODULE 32/33: CONCURRENCY & LOCKING QUERIES
    // ==========================================

    @Query(value = "SELECT * FROM products WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Product> findByIdWithPessimisticLock(@Param("id") Integer id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE products SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity", nativeQuery = true)
    int decrementStockAtomic(@Param("id") Integer id, @Param("quantity") Integer quantity);
}
