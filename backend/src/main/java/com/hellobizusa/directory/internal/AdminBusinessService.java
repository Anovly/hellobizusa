package com.hellobizusa.directory.internal;

import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.BusinessClaimApproved;
import com.hellobizusa.shared.events.Events.BusinessClaimDeclined;
import com.hellobizusa.shared.events.Events.BusinessUnpublished;
import org.springframework.modulith.events.ApplicationModuleListener;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin portal: review queue, approve/reject/suspend, edit any listing. */
@Service
@Transactional
public class AdminBusinessService {
    private final BusinessRepository repo;
    private final BusinessViews views;
    private final ApplicationEventPublisher events;

    AdminBusinessService(BusinessRepository repo, BusinessViews views, ApplicationEventPublisher events) {
        this.repo = repo;
        this.views = views;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public Page<BusinessViews.Manage> list(String status, String state, String q, int page) {
        Specification<Business> spec = (root, query, cb) -> cb.conjunction();
        if (status != null && !status.isBlank()) spec = spec.and((r, qy, cb) -> cb.equal(r.get("status"), Business.Status.valueOf(status)));
        if (state != null && !state.isBlank()) spec = spec.and((r, qy, cb) -> cb.equal(r.get("state"), state.toUpperCase()));
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((r, qy, cb) -> cb.or(cb.like(cb.lower(r.get("name")), like), cb.like(cb.lower(r.get("city")), like)));
        }
        return repo.findAll(spec, PageRequest.of(Math.max(page, 0), 25, Sort.by(Sort.Direction.DESC, "updatedAt"))).map(views::manage);
    }

    @Transactional(readOnly = true)
    public BusinessViews.Manage get(UUID id) { return views.manage(find(id)); }

    /**
     * Admin adds a business directly (e.g. after a phone call with the owner, or from a source).
     * publishNow = true makes it live immediately as "Listed by HelloBizUSA" (not yet owner-verified).
     */
    public BusinessViews.Manage create(BusinessForm form, String sourceName, String sourceUrl, boolean publishNow) {
        Business b = new Business(null);
        form.applyTo(b);
        b.setSource(sourceName, sourceUrl);
        repo.save(b);
        if (publishNow) {
            b.publish();
            events.publishEvent(views.snapshot(b));
        }
        return views.manage(b);
    }

    public BusinessViews.Manage update(UUID id, BusinessForm form) {
        Business b = find(id);
        form.applyTo(b);
        if (b.isPublished()) events.publishEvent(views.snapshot(b));
        return views.manage(b);
    }

    /** Approve: the listing goes live, the AI index updates and the owner's request completes with a link. */
    public BusinessViews.Manage approve(UUID id) {
        Business b = find(id);
        b.publish();
        events.publishEvent(views.snapshot(b));
        return views.manage(b);
    }

    public BusinessViews.Manage reject(UUID id, String reason) {
        if (reason == null || reason.isBlank()) throw ApiErrors.badRequest("Please give the owner a reason.");
        Business b = find(id);
        b.setStatus(Business.Status.REJECTED);
        b.setReviewNote(reason.trim());
        events.publishEvent(new BusinessUnpublished(b.getId(), reason.trim()));
        return views.manage(b);
    }

    public BusinessViews.Manage suspend(UUID id, String reason) {
        Business b = find(id);
        b.setStatus(Business.Status.SUSPENDED);
        b.setReviewNote(reason);
        events.publishEvent(new BusinessUnpublished(b.getId(), reason));
        return views.manage(b);
    }

    /** Call-list filter: listings from public sources by outreach status. */
    @Transactional(readOnly = true)
    public Page<BusinessViews.Manage> outreachList(String outreach, String state, int page) {
        Specification<Business> spec = (r, q, cb) -> cb.notEqual(r.get("verification"), Business.Verification.OWNER_VERIFIED);
        if (outreach != null && !outreach.isBlank()) spec = spec.and((r, q, cb) -> cb.equal(r.get("outreachStatus"), Business.Outreach.valueOf(outreach)));
        if (state != null && !state.isBlank()) spec = spec.and((r, q, cb) -> cb.equal(r.get("state"), state.toUpperCase()));
        return repo.findAll(spec, PageRequest.of(Math.max(page, 0), 50, Sort.by("state", "city", "name"))).map(views::manage);
    }

    public BusinessViews.Manage logOutreach(UUID id, String status, String note) {
        Business b = find(id);
        b.logOutreach(Business.Outreach.valueOf(status), note);
        if (b.isPublished()) events.publishEvent(views.snapshot(b));
        return views.manage(b);
    }

    /** Applied when an admin completes the claim request in the portal. */
    @ApplicationModuleListener
    void on(BusinessClaimApproved e) {
        repo.findById(e.businessId()).ifPresent(b -> {
            // Never move a listing away from an owner it already belongs to (e.g. a second, stale claim approved later).
            if (b.getOwnerId() != null && !b.getOwnerId().equals(e.ownerId())) return;
            b.assignOwner(e.ownerId());
            if (b.isPublished()) events.publishEvent(views.snapshot(b));
        });
    }

    /** Applied when an admin cancels a claim request: frees the listing so its real owner can claim it. */
    @ApplicationModuleListener
    void on(BusinessClaimDeclined e) {
        repo.findById(e.businessId()).ifPresent(b -> b.clearClaim(e.ownerId()));
    }

    private Business find(UUID id) {
        return repo.findById(id).orElseThrow(() -> ApiErrors.notFound("Business"));
    }
}
