package com.hellobizusa.identity.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface VerificationCodeRepository extends JpaRepository<VerificationCode, UUID> {
    Optional<VerificationCode> findFirstByOwnerIdAndChannelOrderByExpiresAtDesc(UUID ownerId, VerificationCode.Channel channel);
}
