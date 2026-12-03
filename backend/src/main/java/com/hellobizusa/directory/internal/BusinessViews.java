package com.hellobizusa.directory.internal;

import com.hellobizusa.shared.AppProperties;
import com.hellobizusa.shared.events.Events.BusinessPublished;
import com.hellobizusa.shared.events.Events.CouponInfo;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Maps entities to the JSON the frontend sees, and to the event snapshot other modules use. */
@Component
public class BusinessViews {
    private final int minToShowStars;

    BusinessViews(AppProperties props) {
        this.minToShowStars = props.reviews().minToShowStars();
    }

    /** Stars appear only after the minimum number of reviews; the count always shows. */
    public record Rating(long count, Double average, boolean showStars, int minToShowStars) {}

    public record MediaView(UUID id, String kind, String url, String caption, Integer durationSeconds) {}

    public record CouponView(UUID id, String title, String details, String code, String discountType,
                             BigDecimal discountValue, LocalDate startsOn, LocalDate endsOn, boolean active, boolean live) {}

    public record Card(UUID id, String name, String category, String subtitle, String area, String city, String state,
                       String address, String phone, String website, boolean womenOwned, String minorityOwned,
                       boolean online, String topic, List<String> tags, String art, String coverUrl,
                       Rating rating, String verification, boolean hasCoupon, String blurb, Deal deal) {}

    /** The best live coupon, summarised for cards: label like "10% OFF", "$5 OFF", "FREE ITEM" or "DEAL". */
    public record Deal(String label, String title, String code, LocalDate endsOn) {}

    public record Detail(Card card, String description, List<String> highlights, String ownerNote, String hours,
                         List<MediaView> media, List<CouponView> coupons, String sourceName, String sourceUrl) {}

    /** What the owner and admins see (includes status and registration). */
    public record Manage(Detail detail, String status, String reviewNote, String legalName, String registrationState,
                         String registrationNumber, String entityType, UUID ownerId, Instant createdAt, Instant updatedAt,
                         String outreachStatus, String outreachNote, Instant lastContactedAt, UUID claimOwnerId) {}

    Rating rating(Business b) {
        boolean show = b.getReviewCount() >= minToShowStars;
        Double avg = show ? Math.round(b.getRatingAvg() * 10) / 10.0 : null;
        return new Rating(b.getReviewCount(), avg, show, minToShowStars);
    }

    Card card(Business b) {
        LocalDate today = LocalDate.now();
        String cover = b.getMedia().stream().filter(m -> m.getKind() == MediaItem.Kind.IMAGE).map(MediaItem::getUrl).findFirst().orElse(null);
        boolean coupon = b.getCoupons().stream().anyMatch(c -> c.isLive(today));
        return new Card(b.getId(), b.getName(), b.getCategory(), b.getSubtitle(), b.getArea(), b.getCity(), b.getState(),
            b.getAddress(), b.getPhone(), b.getWebsite(), b.isWomenOwned(), b.getMinorityOwned(), b.isOnline(), b.getTopic(),
            List.copyOf(b.getTags()), b.getArt(), cover, rating(b), b.getVerification().name(), coupon, blurb(b.getDescription()),
            b.getCoupons().stream().filter(c -> c.isLive(today)).findFirst().map(BusinessViews::deal).orElse(null));
    }

    static Deal deal(Coupon c) {
        return new Deal(dealLabel(c.getDiscountType().name(), c.getDiscountValue()), c.getTitle(), c.getCode(), c.getEndsOn());
    }

    static String dealLabel(String type, java.math.BigDecimal value) {
        String v = value == null ? null : value.stripTrailingZeros().toPlainString();
        return switch (type) {
            case "PERCENT" -> v == null ? "DEAL" : v + "% OFF";
            case "AMOUNT" -> v == null ? "DEAL" : "$" + v + " OFF";
            case "FREE_ITEM" -> "FREE ITEM";
            default -> "DEAL";
        };
    }

    /** Short description for cards: about two lines, cut at a word. */
    static String blurb(String description) {
        if (description == null || description.isBlank()) return null;
        String d = description.strip();
        if (d.length() <= 170) return d;
        int cut = d.lastIndexOf(' ', 165);
        return d.substring(0, cut > 100 ? cut : 165).replaceAll("[,;:.\\s]+$", "") + "…";
    }

    Detail detail(Business b, boolean includeInactiveCoupons) {
        LocalDate today = LocalDate.now();
        List<MediaView> media = b.getMedia().stream()
            .map(m -> new MediaView(m.getId(), m.getKind().name(), m.getUrl(), m.getCaption(), m.getDurationSeconds())).toList();
        List<CouponView> coupons = b.getCoupons().stream()
            .filter(c -> includeInactiveCoupons || c.isLive(today))
            .map(c -> new CouponView(c.getId(), c.getTitle(), c.getDetails(), c.getCode(), c.getDiscountType().name(),
                c.getDiscountValue(), c.getStartsOn(), c.getEndsOn(), c.isActive(), c.isLive(today))).toList();
        return new Detail(card(b), b.getDescription(), List.copyOf(b.getHighlights()), b.getOwnerNote(), b.getHours(),
            media, coupons, b.getSourceName(), b.getSourceUrl());
    }

    Manage manage(Business b) {
        return new Manage(detail(b, true), b.getStatus().name(), b.getReviewNote(), b.getLegalName(), b.getRegistrationState(),
            b.getRegistrationNumber(), b.getEntityType(), b.getOwnerId(), b.getCreatedAt(), b.getUpdatedAt(),
            b.getOutreachStatus().name(), b.getOutreachNote(), b.getLastContactedAt(), b.getClaimOwnerId());
    }

    BusinessPublished snapshot(Business b) {
        LocalDate today = LocalDate.now();
        List<CouponInfo> coupons = b.getCoupons().stream().filter(c -> c.isLive(today))
            .map(c -> new CouponInfo(c.getTitle(), c.getDetails(), c.getCode(), c.getDiscountType().name(), c.getDiscountValue())).toList();
        return new BusinessPublished(b.getId(), b.getName(), b.getCategory(), b.getSubtitle(), b.getDescription(),
            b.getCity(), b.getState(), b.getArea(), b.getAddress(), b.getPhone(), b.getWebsite(),
            b.isWomenOwned(), b.getMinorityOwned(), b.isOnline(), b.getTopic(),
            List.copyOf(b.getTags()), List.copyOf(b.getHighlights()), coupons);
    }
}
