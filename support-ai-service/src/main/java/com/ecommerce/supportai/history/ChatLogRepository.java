package com.ecommerce.supportai.history;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatLogRepository extends JpaRepository<ChatLogEntry, Long> {

    List<ChatLogEntry> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    void deleteByUserId(Long userId);
}
