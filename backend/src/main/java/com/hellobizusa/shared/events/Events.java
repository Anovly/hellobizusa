package com.hellobizusa.shared.events;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Event contracts between modules. Today they travel in-process (Spring Modulith keeps a
 * JDBC log so none are lost on restart). Tomorrow the same records can be published to a
 * message broker when modules become separate services.
 */
public final class Events {
    private Events() {}

    /** A new owner account was created. */
    public record OwnerRegistered(UUID ownerId, String email, String fullName, String phone) {}

    /** Password changed or reset: the owner gets a security email. */
    public record PasswordChanged(UUID ownerId, String email, String fullName, boolean viaReset) {}

    /** An owner submitted a business for review. */
    public record BusinessSubmitted(UUID businessId, String name, String city, String state, UUID ownerId, String ownerEmail) {}

    /** Something an admin may want to look at: new photo, video, coupon or edited details. */
    public record BusinessContentChanged(UUID businessId, String businessName, String kind, String summary, UUID ownerId) {}

    /**
     * A business is live (or its public details changed). Carries a full snapshot so other
     * modules (AI index, reviews) never have to call back into the directory.
     */
    public record BusinessPublished(
        UUID businessId, String name, String category, String subtitle, String description,
        String city, String state, String area, String address, String phone, String website,
        boolean womenOwned, String minorityOwned, boolean online, String topic,
        List<String> tags, List<String> highlights, List<CouponInfo> coupons) {}

    public record CouponInfo(String title, String details, String code, String discountType, BigDecimal discountValue) {}

    /** A signed-in owner says a listing our team added is theirs. */
    public record BusinessClaimRequested(UUID businessId, String businessName, String city, String state,
                                         UUID ownerId, String ownerEmail, String ownerName, String message) {}

    /** Admin approved a claim from the portal; the directory assigns the listing to the owner. */
    public record BusinessClaimApproved(UUID businessId, UUID ownerId) {}

    /** Admin cancelled (declined) a claim request; the directory frees the listing for other claims. */
    public record BusinessClaimDeclined(UUID businessId, UUID ownerId) {}

    /** An owner asked to move to another plan. Admin approves it after payment (or Stripe webhook later). */
    public record PlanChangeRequested(UUID ownerId, String ownerEmail, String ownerName, String fromPlan, String toPlan, String paymentUrl) {}

    /** An admin approved a plan change from the portal; identity applies it. */
    public record PlanChangeApproved(UUID ownerId, String toPlan) {}

    /** A business was hidden (rejected, suspended or removed). */
    public record BusinessUnpublished(UUID businessId, String reason) {}

    /** Review totals changed for a business. */
    public record ReviewStatsChanged(UUID businessId, long reviewCount, double averageRating) {}

    /** Someone asked for a website build or redesign. ownerId is null for visitors without an account. */
    public record WebsiteRequested(UUID websiteRequestId, UUID ownerId, String packageName, String businessName,
                                   String contactName, String email, String phone, String need, String notes) {}

    /**
     * A portal request changed: new request, new message, status change or completion.
     * byAdmin = true means the team acted (notify the owner); false means the owner acted (alert admins).
     */
    public record RequestUpdated(UUID requestId, String requestNumber, UUID ownerId, String ownerEmail, String title,
                                 String status, String message, String link, boolean byAdmin, boolean created) {}
}
