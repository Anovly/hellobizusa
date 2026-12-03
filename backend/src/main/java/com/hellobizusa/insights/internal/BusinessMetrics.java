package com.hellobizusa.insights.internal;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.requests.RequestsApi;
import com.hellobizusa.reviews.ReviewsApi;
import com.hellobizusa.shared.events.Events.*;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Business observability. Exposed at /actuator/prometheus (admin only), e.g.:
 *   hellobiz_businesses{status="PUBLISHED"}, hellobiz_owners_total, hellobiz_reviews_total,
 *   hellobiz_requests_open, hellobiz_events_total{type="BusinessSubmitted"} ...
 * Spring AI adds its own metrics (gen_ai_client_token_usage, gen_ai_client_operation_seconds).
 */
@Component
class BusinessMetrics implements MeterBinder {
    private final DirectoryApi directory;
    private final IdentityApi identity;
    private final ReviewsApi reviews;
    private final RequestsApi requests;
    private final AtomicReference<Snapshot> cache = new AtomicReference<>(new Snapshot(Map.of(), 0, 0, 0, Instant.EPOCH));
    private MeterRegistry registry;

    BusinessMetrics(DirectoryApi directory, IdentityApi identity, ReviewsApi reviews, RequestsApi requests) {
        this.directory = directory;
        this.identity = identity;
        this.reviews = reviews;
        this.requests = requests;
    }

    record Snapshot(Map<String, Long> byStatus, long owners, long reviews, long openRequests, Instant at) {}

    /** Values are refreshed at most every 30 seconds so scraping stays cheap. */
    Snapshot snapshot() {
        Snapshot s = cache.get();
        if (Duration.between(s.at(), Instant.now()).getSeconds() < 30) return s;
        Snapshot fresh = new Snapshot(directory.countByStatus(), identity.countOwners(), reviews.totalReviews(), requests.openCount(), Instant.now());
        cache.set(fresh);
        return fresh;
    }

    @Override
    public void bindTo(MeterRegistry r) {
        this.registry = r;
        for (String status : new String[] {"DRAFT", "PENDING_REVIEW", "PUBLISHED", "REJECTED", "SUSPENDED"}) {
            Gauge.builder("hellobiz.businesses", () -> snapshot().byStatus().getOrDefault(status, 0L))
                .tag("status", status).description("Businesses by status").register(r);
        }
        Gauge.builder("hellobiz.owners.total", () -> snapshot().owners()).description("Owner accounts").register(r);
        Gauge.builder("hellobiz.reviews.total", () -> snapshot().reviews()).description("Visible star ratings").register(r);
        Gauge.builder("hellobiz.requests.open", () -> snapshot().openRequests()).description("Open portal requests").register(r);
    }

    private void count(String type) {
        if (registry != null) registry.counter("hellobiz.events", "type", type).increment();
    }

    // Plain (synchronous) listeners: counting only, no database work.
    @EventListener void on(OwnerRegistered e) { count("OwnerRegistered"); }
    @EventListener void on(BusinessSubmitted e) { count("BusinessSubmitted"); }
    @EventListener void on(BusinessPublished e) { count("BusinessPublished"); }
    @EventListener void on(BusinessContentChanged e) { count("BusinessContentChanged." + e.kind()); }
    @EventListener void on(WebsiteRequested e) { count("WebsiteRequested"); }
    @EventListener void on(PlanChangeRequested e) { count("PlanChangeRequested." + e.toPlan()); }
    @EventListener void on(BusinessClaimRequested e) { count("BusinessClaimRequested"); }
}
