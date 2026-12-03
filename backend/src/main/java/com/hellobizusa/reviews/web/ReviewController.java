package com.hellobizusa.reviews.web;

import com.hellobizusa.reviews.internal.ReviewService;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
class ReviewController {
    private final ReviewService reviews;
    private final RateLimiter limiter;

    ReviewController(ReviewService reviews, RateLimiter limiter) {
        this.reviews = reviews;
        this.limiter = limiter;
    }

    record RateRequest(@Min(1) @Max(5) int stars) {}

    /** The browser sends a random device id (kept in localStorage) in the X-Device-Id header. */
    @PostMapping("/api/reviews/{businessId}")
    ReviewService.Summary rate(@PathVariable UUID businessId, @Valid @RequestBody RateRequest r,
                               @RequestHeader("X-Device-Id") String deviceId, HttpServletRequest http) {
        String ip = ClientInfo.ip(http);
        limiter.check("rate:" + ip, 30, 3600);
        return reviews.rate(businessId, r.stars(), deviceId, ip);
    }

    @GetMapping("/api/reviews/{businessId}")
    ReviewService.Summary summary(@PathVariable UUID businessId,
                                  @RequestHeader(value = "X-Device-Id", required = false) String deviceId) {
        return reviews.summary(businessId, deviceId);
    }

    // ---- admin moderation ----
    @GetMapping("/api/admin/reviews")
    List<ReviewService.AdminRow> recent(@RequestParam(required = false) UUID businessId) {
        return reviews.recent(businessId);
    }

    record HideRequest(boolean hidden) {}

    @PutMapping("/api/admin/reviews/{reviewId}")
    void hide(@PathVariable UUID reviewId, @RequestBody HideRequest r) {
        reviews.setHidden(reviewId, r.hidden());
    }
}
