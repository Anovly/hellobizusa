package com.hellobizusa.identity.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;

interface OwnerAccountRepository extends JpaRepository<OwnerAccount, UUID> {
    Optional<OwnerAccount> findByEmailIgnoreCase(String email);
    Optional<OwnerAccount> findByStripeSubscriptionId(String subscriptionId);
    boolean existsByEmailIgnoreCase(String email);
    @Query("select a.passwordChangedAt from OwnerAccount a where a.id = ?1")
    Optional<Instant> findPasswordChangedAt(UUID id);
    Page<OwnerAccount> findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(String e, String n, Pageable p);
}
