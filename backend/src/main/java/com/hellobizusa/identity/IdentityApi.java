package com.hellobizusa.identity;

import java.util.Optional;
import java.util.UUID;

/** What other modules may ask the identity module. */
public interface IdentityApi {
    Optional<OwnerView> findOwner(UUID ownerId);
    Plan planOf(UUID ownerId);
    long countOwners();

    /**
     * True when the owner confirmed BOTH an email code and a phone code within the
     * step-up window (hellobiz.security.step-up-minutes). Required before uploads,
     * submissions and update requests.
     */
    boolean hasRecentVerification(UUID ownerId);

    /** Throws 403 VERIFY_REQUIRED when {@link #hasRecentVerification} is false. */
    default void requireRecentVerification(UUID ownerId) {
        if (!hasRecentVerification(ownerId)) throw com.hellobizusa.shared.ApiErrors.verifyRequired();
    }
}
