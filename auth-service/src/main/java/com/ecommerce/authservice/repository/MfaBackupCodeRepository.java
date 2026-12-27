package com.ecommerce.authservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.authservice.entity.MfaBackupCode;

@Repository
public interface MfaBackupCodeRepository extends JpaRepository<MfaBackupCode, Long> {

    Optional<MfaBackupCode> findByUserIdAndCodeHashAndUsedFalse(Long userId, String codeHash);

    void deleteByUserId(Long userId);
}
