package com.ecommerce.catalogservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.catalogservice.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);

    Optional<Review> findByProductIdAndUserId(Long productId, Long userId);

    List<Review> findByUserIdOrderByUpdatedAtDesc(Long userId);

    /** rows of [productId, average, count] */
    @Query("""
            SELECT r.productId, AVG(r.rating), COUNT(r)
            FROM Review r
            WHERE r.productId IN :ids
            GROUP BY r.productId
            """)
    List<Object[]> aggregateByProductIds(@Param("ids") Collection<Long> ids);
}
