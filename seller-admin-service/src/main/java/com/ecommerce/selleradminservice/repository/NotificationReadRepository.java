package com.ecommerce.selleradminservice.repository;

import com.ecommerce.selleradminservice.entity.NotificationRead;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationReadRepository extends JpaRepository<NotificationRead, Long> {

    List<NotificationRead> findBySellerId(Long sellerId);
}
