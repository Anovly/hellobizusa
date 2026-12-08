package com.hellobizusa.identity.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A Stripe webhook event we already handled (makes repeated deliveries harmless). */
@Entity
@Table(name = "stripe_event", schema = "identity")
class StripeEvent {
    @Id private String id;
    @Column(nullable = false) private String type;
    @Column(name = "owner_id") private UUID ownerId;
    @Column(nullable = false) private String result;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected StripeEvent() {}

    StripeEvent(String id, String type, UUID ownerId, String result) {
        this.id = id; this.type = type; this.ownerId = ownerId;
        this.result = result.length() > 300 ? result.substring(0, 300) : result;
        this.createdAt = Instant.now();
    }
}
