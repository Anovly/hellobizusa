package com.hellobizusa.identity;

import java.time.Instant;
import java.util.UUID;

public record OwnerView(UUID id, String email, String fullName, String phone, String role, Plan plan,
                        boolean emailVerified, boolean phoneVerified, Instant createdAt, Instant verifiedUntil) {
    public boolean contactVerified() { return emailVerified && phoneVerified; }
}
