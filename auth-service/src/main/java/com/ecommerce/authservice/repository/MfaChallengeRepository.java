package com.ecommerce.authservice.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.authservice.entity.MfaChallenge;

@Repository
public interface MfaChallengeRepository extends JpaRepository<MfaChallenge, Long> {

    Optional<MfaChallenge> findByTokenHash(String tokenHash);

    void deleteByExpiresAtBefore(LocalDateTime time);
}
