package com.hellobizusa.shared.security;

import java.time.Instant;
import java.util.UUID;

/**
 * Lets the identity module reject tokens issued before a password change (sign out other devices).
 * Lives in shared so the security setup doesn't depend on the identity module.
 */
public interface TokenRevocation {
    boolean isRevoked(UUID subject, Instant issuedAt);
}
