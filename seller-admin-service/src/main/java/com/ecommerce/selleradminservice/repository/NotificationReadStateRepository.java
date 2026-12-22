package com.ecommerce.selleradminservice.repository;

import com.ecommerce.selleradminservice.entity.NotificationReadState;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationReadStateRepository
        extends JpaRepository<NotificationReadState, Long> {
}
