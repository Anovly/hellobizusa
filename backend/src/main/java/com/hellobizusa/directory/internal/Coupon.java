package com.hellobizusa.directory.internal;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "coupon", schema = "directory")
class Coupon {
    /** PERCENT = 15% off; AMOUNT = $10 off; FREE_ITEM = free dessert; OTHER = anything else (text only). */
    enum DiscountType { PERCENT, AMOUNT, FREE_ITEM, OTHER }

    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "business_id") private Business business;
    @Column(nullable = false) private String title;
    @Column(columnDefinition = "text") private String details;
    private String code;
    @Enumerated(EnumType.STRING) @Column(name = "discount_type", nullable = false) private DiscountType discountType;
    @Column(name = "discount_value") private BigDecimal discountValue;
    @Column(name = "starts_on") private LocalDate startsOn;
    @Column(name = "ends_on") private LocalDate endsOn;
    private boolean active = true;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected Coupon() {}

    Coupon(Business business) {
        this.id = UUID.randomUUID();
        this.business = business;
        this.createdAt = Instant.now();
    }

    /** Shown to visitors only when active and within its dates. */
    boolean isLive(LocalDate today) {
        return active && (startsOn == null || !today.isBefore(startsOn)) && (endsOn == null || !today.isAfter(endsOn));
    }

    UUID getId() { return id; }
    String getTitle() { return title; } void setTitle(String v) { title = v; }
    String getDetails() { return details; } void setDetails(String v) { details = v; }
    String getCode() { return code; } void setCode(String v) { code = v; }
    DiscountType getDiscountType() { return discountType; } void setDiscountType(DiscountType v) { discountType = v; }
    BigDecimal getDiscountValue() { return discountValue; } void setDiscountValue(BigDecimal v) { discountValue = v; }
    LocalDate getStartsOn() { return startsOn; } void setStartsOn(LocalDate v) { startsOn = v; }
    LocalDate getEndsOn() { return endsOn; } void setEndsOn(LocalDate v) { endsOn = v; }
    boolean isActive() { return active; } void setActive(boolean v) { active = v; }
    Instant getCreatedAt() { return createdAt; }
}
