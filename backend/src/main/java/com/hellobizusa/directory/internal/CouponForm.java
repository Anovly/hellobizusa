package com.hellobizusa.directory.internal;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponForm(
    @NotBlank @Size(max = 100) String title,
    @Size(max = 500) String details,
    @Size(max = 30) String code,
    @NotNull Coupon.DiscountType discountType,
    @DecimalMin("0") @DecimalMax("100000") BigDecimal discountValue,
    LocalDate startsOn,
    LocalDate endsOn,
    boolean active) {

    void applyTo(Coupon c) {
        if (discountType == Coupon.DiscountType.PERCENT && (discountValue == null || discountValue.compareTo(BigDecimal.valueOf(100)) > 0))
            throw new IllegalArgumentException("Percent discount must be between 0 and 100");
        if (startsOn != null && endsOn != null && endsOn.isBefore(startsOn))
            throw new IllegalArgumentException("End date must be after the start date");
        c.setTitle(title.trim());
        c.setDetails(details);
        c.setCode(code == null || code.isBlank() ? null : code.trim().toUpperCase());
        c.setDiscountType(discountType);
        c.setDiscountValue(discountValue);
        c.setStartsOn(startsOn);
        c.setEndsOn(endsOn);
        c.setActive(active);
    }
}
