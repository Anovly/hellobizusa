package com.hellobizusa.identity.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** One-time 6-digit code for email or phone. Only a hash of the code is stored. */
@Entity
@Table(name = "verification_code", schema = "identity")
class VerificationCode {
    enum Channel { EMAIL, PHONE }

    @Id private UUID id;
    @Column(name = "owner_id", nullable = false) private UUID ownerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Channel channel;
    @Column(name = "code_hash", nullable = false) private String codeHash;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    private int attempts;
    @Column(name = "used_at") private Instant usedAt;

    protected VerificationCode() {}

    VerificationCode(UUID ownerId, Channel channel, String codeHash, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.channel = channel;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    boolean usable() { return usedAt == null && attempts < 5 && Instant.now().isBefore(expiresAt); }
    void failedAttempt() { attempts++; }
    void use() { usedAt = Instant.now(); }
    String getCodeHash() { return codeHash; }
}
