package com.ecommerce.orderservice.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.orderservice.entity.ReturnRequest;
import com.ecommerce.orderservice.entity.ReturnStatus;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    List<ReturnRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ReturnRequest> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    boolean existsByOrderIdAndStatusIn(Long orderId, Collection<ReturnStatus> statuses);

    List<ReturnRequest> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT DISTINCT r
            FROM ReturnRequest r, Order o
            JOIN o.items i
            WHERE r.orderId = o.id AND i.sellerId = :sellerId
            ORDER BY r.createdAt DESC
            """)
    List<ReturnRequest> findForSeller(@Param("sellerId") Long sellerId);
}
