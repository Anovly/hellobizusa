package com.hellobizusa.directory.internal;

import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.BusinessClaimRequested;
import com.hellobizusa.shared.events.Events.BusinessContentChanged;
import com.hellobizusa.shared.events.Events.BusinessSubmitted;
import com.hellobizusa.shared.storage.MediaTypes;
import com.hellobizusa.shared.storage.StorageService;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Everything a business owner does in their portal. Every change that others will see
 * (details, photos, videos, coupons, submitting) needs fresh email + phone codes, and
 * raises a BusinessContentChanged / BusinessSubmitted event so admins get an alert.
 */
@Service
@Transactional
public class OwnerBusinessService {
    private final BusinessRepository repo;
    private final BusinessViews views;
    private final IdentityApi identity;
    private final StorageService storage;
    private final DirectoryProperties props;
    private final ApplicationEventPublisher events;

    OwnerBusinessService(BusinessRepository repo, BusinessViews views, IdentityApi identity, StorageService storage,
                         DirectoryProperties props, ApplicationEventPublisher events) {
        this.repo = repo;
        this.views = views;
        this.identity = identity;
        this.storage = storage;
        this.props = props;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<BusinessViews.Manage> mine(UUID ownerId) {
        return repo.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream().map(views::manage).toList();
    }

    @Transactional(readOnly = true)
    public BusinessViews.Manage get(UUID ownerId, UUID id) {
        return views.manage(owned(ownerId, id));
    }

    /** Limits for the owner's current plan, so the portal can show "3 of 10 photos". */
    @Transactional(readOnly = true)
    public DirectoryProperties.Limits limits(UUID ownerId) {
        return props.limitsFor(identity.planOf(ownerId));
    }

    /** "This is my business": owner claims a listing our team added. Admin approves in the portal. */
    public void claim(UUID ownerId, UUID businessId, String message) {
        identity.requireRecentVerification(ownerId);
        OwnerView owner = identity.findOwner(ownerId).orElseThrow();
        Business b = repo.findById(businessId).filter(Business::isPublished).orElseThrow(() -> ApiErrors.notFound("Business"));
        if (b.getOwnerId() != null) throw ApiErrors.conflict("This listing already has a verified owner. Contact us if this is a mistake.");
        if (ownerId.equals(b.getClaimOwnerId())) throw ApiErrors.conflict("You already sent a claim for this listing. You can follow it in your portal.");
        if (b.getClaimOwnerId() != null) throw ApiErrors.conflict("Someone has already asked to claim this listing and our team is reviewing it. Contact us if this is your business.");
        b.requestClaim(ownerId);
        events.publishEvent(new BusinessClaimRequested(b.getId(), b.getName(), b.getCity(), b.getState(),
            ownerId, owner.email(), owner.fullName(), message));
    }

    public BusinessViews.Manage create(UUID ownerId, BusinessForm form) {
        Business b = new Business(ownerId);
        form.applyTo(b);
        return views.manage(repo.save(b));
    }

    public BusinessViews.Manage update(UUID ownerId, UUID id, BusinessForm form) {
        identity.requireRecentVerification(ownerId);
        Business b = owned(ownerId, id);
        form.applyTo(b);
        if (b.getStatus() == Business.Status.REJECTED) b.setStatus(Business.Status.DRAFT);
        changed(b, "details", "Business details were updated");
        return views.manage(b);
    }

    /** Sends the listing to our team. Needs verified email + phone and the state registration details. */
    public BusinessViews.Manage submit(UUID ownerId, UUID id) {
        identity.requireRecentVerification(ownerId);
        OwnerView owner = identity.findOwner(ownerId).orElseThrow();
        Business b = owned(ownerId, id);
        if (isBlank(b.getLegalName()) || isBlank(b.getRegistrationState()) || isBlank(b.getRegistrationNumber()) || isBlank(b.getEntityType()))
            throw ApiErrors.badRequest("Add your legal name, registration state, registration number and business type before submitting.");
        if (isBlank(b.getAddress()) && !b.isOnline()) throw ApiErrors.badRequest("Add your business address before submitting.");
        if (b.getStatus() == Business.Status.PUBLISHED || b.getStatus() == Business.Status.PENDING_REVIEW) return views.manage(b);
        b.setStatus(Business.Status.PENDING_REVIEW);
        events.publishEvent(new BusinessSubmitted(b.getId(), b.getName(), b.getCity(), b.getState(), ownerId, owner.email()));
        return views.manage(b);
    }

    public BusinessViews.Manage uploadMedia(UUID ownerId, UUID id, MultipartFile file, String caption, Integer durationSeconds) {
        identity.requireRecentVerification(ownerId);
        Business b = owned(ownerId, id);
        DirectoryProperties.Limits limits = props.limitsFor(identity.planOf(ownerId));
        String type = file.getContentType() == null ? "" : file.getContentType();
        boolean video = MediaTypes.VIDEOS.containsKey(type);
        boolean image = MediaTypes.IMAGES.containsKey(type);
        if (!video && !image) throw ApiErrors.badRequest("Please upload a JPG, PNG or WebP photo, or an MP4, WebM or MOV video.");

        long count = b.getMedia().stream().filter(m -> m.getKind() == (video ? MediaItem.Kind.VIDEO : MediaItem.Kind.IMAGE)).count();
        if (video) {
            if (limits.videos() == 0) throw ApiErrors.paymentRequired("Videos are included with paid plans. Switch plans to add a video.");
            if (count >= limits.videos()) throw ApiErrors.badRequest("Your plan allows " + limits.videos() + " video(s). Remove one first.");
            if (file.getSize() > props.maxVideoBytes()) throw ApiErrors.badRequest("Videos can be up to " + props.maxVideoBytes() / 1_000_000 + " MB.");
            if (durationSeconds == null || durationSeconds <= 0 || durationSeconds > limits.maxVideoSeconds())
                throw ApiErrors.badRequest("Videos can be up to " + limits.maxVideoSeconds() + " seconds long.");
        } else {
            if (count >= limits.photos()) throw ApiErrors.paymentRequired("Your plan allows " + limits.photos() + " photo(s). Remove one or switch plans.");
            if (file.getSize() > props.maxImageBytes()) throw ApiErrors.badRequest("Photos can be up to " + props.maxImageBytes() / 1_000_000 + " MB.");
        }
        StorageService.StoredFile stored = storage.store(file, "businesses/" + b.getId());
        b.getMedia().add(new MediaItem(b, video ? MediaItem.Kind.VIDEO : MediaItem.Kind.IMAGE, stored.key(), stored.url(),
            caption == null ? null : caption.strip(), video ? durationSeconds : null, stored.size(), b.getMedia().size()));
        changed(b, video ? "video" : "photo", (video ? "New video" : "New photo") + " uploaded: " + stored.url());
        return views.manage(b);
    }

    public BusinessViews.Manage deleteMedia(UUID ownerId, UUID id, UUID mediaId) {
        Business b = owned(ownerId, id);
        MediaItem m = b.getMedia().stream().filter(x -> x.getId().equals(mediaId)).findFirst().orElseThrow(() -> ApiErrors.notFound("Photo or video"));
        b.getMedia().remove(m);
        storage.delete(m.getStorageKey());
        changed(b, "media-removed", "A " + m.getKind().name().toLowerCase() + " was removed");
        return views.manage(b);
    }

    /** Moves a photo to the front so it becomes the card cover. */
    public BusinessViews.Manage makeCover(UUID ownerId, UUID id, UUID mediaId) {
        Business b = owned(ownerId, id);
        int i = 1;
        for (MediaItem m : b.getMedia()) m.setSortOrder(m.getId().equals(mediaId) ? 0 : i++);
        b.getMedia().sort((x, y) -> Integer.compare(x.getSortOrder(), y.getSortOrder()));
        if (b.isPublished()) events.publishEvent(views.snapshot(b));
        return views.manage(b);
    }

    public BusinessViews.Manage addCoupon(UUID ownerId, UUID id, CouponForm form) {
        identity.requireRecentVerification(ownerId);
        Business b = owned(ownerId, id);
        int max = props.limitsFor(identity.planOf(ownerId)).coupons();
        if (max == 0) throw ApiErrors.paymentRequired("Coupons are included with paid plans. Switch plans to add one.");
        java.time.LocalDate today = java.time.LocalDate.now();
        long current = b.getCoupons().stream().filter(c -> c.getEndsOn() == null || !c.getEndsOn().isBefore(today)).count();
        if (current >= max) throw ApiErrors.badRequest("Your plan allows " + max + " current coupon(s). Pause or delete one first; ended coupons don't count.");
        Coupon c = new Coupon(b);
        form.applyTo(c);
        b.getCoupons().add(c);
        changed(b, "coupon", "New coupon: " + c.getTitle());
        return views.manage(b);
    }

    public BusinessViews.Manage updateCoupon(UUID ownerId, UUID id, UUID couponId, CouponForm form) {
        identity.requireRecentVerification(ownerId);
        Business b = owned(ownerId, id);
        Coupon c = b.getCoupons().stream().filter(x -> x.getId().equals(couponId)).findFirst().orElseThrow(() -> ApiErrors.notFound("Coupon"));
        form.applyTo(c);
        changed(b, "coupon", "Coupon updated: " + c.getTitle());
        return views.manage(b);
    }

    public BusinessViews.Manage deleteCoupon(UUID ownerId, UUID id, UUID couponId) {
        Business b = owned(ownerId, id);
        b.getCoupons().removeIf(c -> c.getId().equals(couponId));
        changed(b, "coupon-removed", "A coupon was removed");
        return views.manage(b);
    }

    private void changed(Business b, String kind, String summary) {
        events.publishEvent(new BusinessContentChanged(b.getId(), b.getName(), kind, summary, b.getOwnerId()));
        if (b.isPublished()) events.publishEvent(views.snapshot(b));   // keep AI search and listings fresh
    }

    private Business owned(UUID ownerId, UUID id) {
        return repo.findById(id).filter(b -> b.ownedBy(ownerId)).orElseThrow(() -> ApiErrors.notFound("Business"));
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
