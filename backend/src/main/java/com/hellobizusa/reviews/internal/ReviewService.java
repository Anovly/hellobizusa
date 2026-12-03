package com.hellobizusa.reviews.internal;

import com.hellobizusa.reviews.ReviewsApi;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.AppProperties;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.events.Events.BusinessPublished;
import com.hellobizusa.shared.events.Events.BusinessUnpublished;
import com.hellobizusa.shared.events.Events.ReviewStatsChanged;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Star ratings. Anti-abuse (no accounts needed to rate):
 * one rating per device per business (re-rating replaces it), max 20 new ratings per IP per day,
 * raw IPs and device ids are never stored (salted SHA-256 only), admins can hide ratings.
 */
@Service
public class ReviewService implements ReviewsApi {
    private final ReviewRepository repo;
    private final ApplicationEventPublisher events;
    private final MeterRegistry meters;
    private final int minToShow;
    private final String salt;

    ReviewService(ReviewRepository repo, ApplicationEventPublisher events, MeterRegistry meters, AppProperties props) {
        this.repo = repo;
        this.events = events;
        this.meters = meters;
        this.minToShow = props.reviews().minToShowStars();
        this.salt = props.jwt().secret();
    }

    public record Summary(UUID businessId, long count, Double average, boolean showStars, int minToShowStars, Integer myStars) {}
    public record AdminRow(UUID id, UUID businessId, int stars, String createdAt, boolean hidden) {}

    @Transactional
    public Summary rate(UUID businessId, int stars, String deviceId, String ip) {
        if (stars < 1 || stars > 5) throw ApiErrors.badRequest("Choose 1 to 5 stars.");
        if (deviceId == null || deviceId.length() < 8 || deviceId.length() > 100) throw ApiErrors.badRequest("Missing device id.");
        if (!repo.isReviewable(businessId)) throw ApiErrors.notFound("Business");
        String device = ClientInfo.sha256(salt + ":device:" + deviceId);
        String ipHash = ClientInfo.sha256(salt + ":ip:" + ip);
        if (repo.countTodayFromIp(ipHash) >= 20) throw ApiErrors.tooMany("Thanks! You've rated a lot today. Please try again tomorrow.");
        boolean isNew = repo.upsert(businessId, stars, device, ipHash);
        meters.counter("hellobiz.reviews.submitted", "kind", isNew ? "new" : "updated").increment();
        return publish(businessId, device);
    }

    @Transactional(readOnly = true)
    public Summary summary(UUID businessId, String deviceIdOrNull) {
        String device = deviceIdOrNull == null ? null : ClientInfo.sha256(salt + ":device:" + deviceIdOrNull);
        return toSummary(businessId, repo.stats(businessId), device);
    }

    @Transactional(readOnly = true)
    public List<AdminRow> recent(UUID businessIdOrNull) {
        return repo.recent(businessIdOrNull, 100).stream()
            .map(r -> new AdminRow(r.id(), r.businessId(), r.stars(), r.createdAt().toString(), r.hidden())).toList();
    }

    @Transactional
    public void setHidden(UUID reviewId, boolean hidden) {
        repo.setHidden(reviewId, hidden).ifPresent(b -> publish(b, null));
    }

    private Summary publish(UUID businessId, String device) {
        ReviewRepository.Stats s = repo.stats(businessId);
        events.publishEvent(new ReviewStatsChanged(businessId, s.count(), s.average()));
        return toSummary(businessId, s, device);
    }

    private Summary toSummary(UUID businessId, ReviewRepository.Stats s, String device) {
        boolean show = s.count() >= minToShow;
        Integer mine = device == null ? null : repo.myStars(businessId, device).orElse(null);
        return new Summary(businessId, s.count(), show ? Math.round(s.average() * 10) / 10.0 : null, show, minToShow, mine);
    }

    // Keep our own list of businesses that can be rated (no call back into the directory).
    @ApplicationModuleListener
    void on(BusinessPublished e) { repo.upsertReviewable(e.businessId(), true); }

    @ApplicationModuleListener
    void on(BusinessUnpublished e) { repo.upsertReviewable(e.businessId(), false); }

    @Override
    public long totalReviews() { return repo.total(); }
}
