package com.hellobizusa.requests.internal;

import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.*;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RequestService implements com.hellobizusa.requests.RequestsApi {
    private static final List<ServiceRequest.Status> OPEN = List.of(
        ServiceRequest.Status.SUBMITTED, ServiceRequest.Status.IN_PROGRESS, ServiceRequest.Status.NEEDS_INFO);

    private final ServiceRequestRepository repo;
    private final IdentityApi identity;
    private final ApplicationEventPublisher events;
    private final String publicUrl;

    RequestService(ServiceRequestRepository repo, IdentityApi identity, ApplicationEventPublisher events,
                   @Value("${hellobiz.public-url:http://localhost:5173}") String publicUrl) {
        this.repo = repo;
        this.identity = identity;
        this.events = events;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    public record MessageView(UUID id, String author, String authorName, String body, String link, Instant createdAt) {}
    public record RequestView(UUID id, String number, String type, String title, String status, UUID subjectId,
                              String contactEmail, String contactName, UUID ownerId, String completionLink,
                              Instant createdAt, Instant updatedAt, Instant completedAt, List<MessageView> messages) {}

    // ---------------- owner ----------------
    @Transactional(readOnly = true)
    public List<RequestView> mine(UUID ownerId) {
        return repo.findByOwnerIdOrderByUpdatedAtDesc(ownerId).stream().map(r -> view(r, false)).toList();
    }

    @Transactional(readOnly = true)
    public RequestView mineOne(UUID ownerId, UUID id) {
        return view(owned(ownerId, id), true);
    }

    /** Owner asks for an update or help. Needs fresh email + phone codes. Gets a request number automatically. */
    public RequestView ownerCreate(UUID ownerId, String type, String title, String body, UUID businessId) {
        identity.requireRecentVerification(ownerId);
        OwnerView o = identity.findOwner(ownerId).orElseThrow();
        ServiceRequest.Type t = "GENERAL".equals(type) ? ServiceRequest.Type.GENERAL : ServiceRequest.Type.UPDATE_REQUEST;
        ServiceRequest r = open(ownerId, o.email(), o.fullName(), t, title.strip(), businessId, null);
        r.addMessage(RequestMessage.Author.OWNER, o.fullName(), body.strip(), null);
        notifyChange(r, body.strip(), null, false, true);
        return view(r, true);
    }

    public RequestView ownerReply(UUID ownerId, UUID id, String body) {
        identity.requireRecentVerification(ownerId);
        ServiceRequest r = owned(ownerId, id);
        if (!r.isOpen()) throw ApiErrors.badRequest("This request is closed. Please open a new one.");
        r.addMessage(RequestMessage.Author.OWNER, r.getContactName(), body.strip(), null);
        if (r.getStatus() == ServiceRequest.Status.NEEDS_INFO) r.setStatus(ServiceRequest.Status.IN_PROGRESS);
        notifyChange(r, body.strip(), null, false, false);
        return view(r, true);
    }

    // ---------------- admin ----------------
    @Transactional(readOnly = true)
    public Page<RequestView> adminList(String status, String type, String q, int page) {
        Specification<ServiceRequest> spec = (root, query, cb) -> cb.conjunction();
        if (status != null && !status.isBlank()) {
            if ("OPEN".equals(status)) spec = spec.and((r, qy, cb) -> r.get("status").in(OPEN));
            else spec = spec.and((r, qy, cb) -> cb.equal(r.get("status"), ServiceRequest.Status.valueOf(status)));
        }
        if (type != null && !type.isBlank()) spec = spec.and((r, qy, cb) -> cb.equal(r.get("type"), ServiceRequest.Type.valueOf(type)));
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((r, qy, cb) -> cb.or(cb.like(cb.lower(r.get("number")), like), cb.like(cb.lower(r.get("title")), like),
                cb.like(cb.lower(r.get("contactEmail")), like)));
        }
        return repo.findAll(spec, PageRequest.of(Math.max(page, 0), 25, Sort.by(Sort.Direction.DESC, "updatedAt"))).map(r -> view(r, false));
    }

    @Transactional(readOnly = true)
    public RequestView adminGet(UUID id) { return view(find(id), true); }

    @Override @Transactional(readOnly = true)
    public long openCount() { return repo.countByStatusIn(OPEN); }

    public RequestView adminReply(UUID id, String adminName, String body, String link) {
        ServiceRequest r = find(id);
        r.addMessage(RequestMessage.Author.ADMIN, adminName, body.strip(), blank(link));
        if (r.getStatus() == ServiceRequest.Status.SUBMITTED) r.setStatus(ServiceRequest.Status.IN_PROGRESS);
        notifyChange(r, body.strip(), blank(link), true, false);
        return view(r, true);
    }

    public RequestView adminSetStatus(UUID id, String adminName, String status, String note) {
        ServiceRequest r = find(id);
        ServiceRequest.Status s = ServiceRequest.Status.valueOf(status);
        if (s == ServiceRequest.Status.COMPLETED) return adminComplete(id, adminName, note, null);
        boolean wasOpen = r.isOpen();
        r.setStatus(s);
        if (s == ServiceRequest.Status.CANCELLED && wasOpen && r.getType() == ServiceRequest.Type.CLAIM && r.getSubjectId() != null)
            events.publishEvent(new BusinessClaimDeclined(r.getSubjectId(), r.getOwnerId()));
        String msg = "Status changed to " + label(s) + (note == null || note.isBlank() ? "" : ": " + note.strip());
        r.addMessage(RequestMessage.Author.ADMIN, adminName, msg, null);
        notifyChange(r, msg, null, true, false);
        return view(r, true);
    }

    /**
     * Mark done. The owner sees "Completed" with the link (e.g. the live listing or new website).
     * Plan changes and claims are applied here through events to the owning module.
     */
    public RequestView adminComplete(UUID id, String adminName, String note, String link) {
        ServiceRequest r = find(id);
        if (!r.isOpen()) throw ApiErrors.badRequest("This request is already closed.");
        String finalLink = blank(link);
        switch (r.getType()) {
            case PLAN_CHANGE -> events.publishEvent(new PlanChangeApproved(r.getOwnerId(), r.getPayload()));
            case CLAIM -> {
                events.publishEvent(new BusinessClaimApproved(r.getSubjectId(), r.getOwnerId()));
                if (finalLink == null) finalLink = publicUrl + "/business/" + r.getSubjectId();
            }
            case LISTING_REVIEW, UPDATE_REQUEST -> { if (finalLink == null && r.getSubjectId() != null) finalLink = publicUrl + "/business/" + r.getSubjectId(); }
            default -> { }
        }
        String msg = note == null || note.isBlank() ? "Completed." : note.strip();
        complete(r, adminName, msg, finalLink);
        return view(r, true);
    }

    // ---------------- events from other modules ----------------
    @ApplicationModuleListener
    void on(BusinessSubmitted e) {
        ServiceRequest r = open(e.ownerId(), e.ownerEmail(), null, ServiceRequest.Type.LISTING_REVIEW,
            "Listing review: " + e.name() + " (" + e.city() + ", " + e.state() + ")", e.businessId(), null);
        String msg = "Thanks! We received your listing. We'll check your state registration and contact details, usually within 2 business days.";
        r.addMessage(RequestMessage.Author.SYSTEM, "HelloBizUSA", msg, null);
        notifyChange(r, msg, null, false, true);
    }

    /** When a listing goes live, its open review request completes with the public link. */
    @ApplicationModuleListener
    void on(BusinessPublished e) {
        repo.findFirstByTypeAndSubjectIdAndStatusInOrderByCreatedAtDesc(ServiceRequest.Type.LISTING_REVIEW, e.businessId(), OPEN)
            .ifPresent(r -> complete(r, "HelloBizUSA", "Your listing is live!", publicUrl + "/business/" + e.businessId()));
    }

    @ApplicationModuleListener
    void on(BusinessUnpublished e) {
        repo.findFirstByTypeAndSubjectIdAndStatusInOrderByCreatedAtDesc(ServiceRequest.Type.LISTING_REVIEW, e.businessId(), OPEN)
            .ifPresent(r -> {
                r.setStatus(ServiceRequest.Status.NEEDS_INFO);
                String msg = "We need a few changes before your listing can go live: " + (e.reason() == null ? "" : e.reason());
                r.addMessage(RequestMessage.Author.ADMIN, "HelloBizUSA", msg, null);
                notifyChange(r, msg, null, true, false);
            });
    }

    @ApplicationModuleListener
    void on(WebsiteRequested e) {
        ServiceRequest r = open(e.ownerId(), e.email(), e.contactName(), ServiceRequest.Type.WEBSITE_BUILD,
            "Website: " + e.packageName() + " for " + e.businessName(), e.websiteRequestId(), null);
        String msg = e.need() + (e.phone() == null ? "" : "\nPhone: " + e.phone()) + (e.notes() == null || e.notes().isBlank() ? "" : "\n" + e.notes());
        r.addMessage(RequestMessage.Author.OWNER, e.contactName(), msg, null);
        r.addMessage(RequestMessage.Author.SYSTEM, "HelloBizUSA", "Thanks! We'll reach out within 1 business day to plan your website.", null);
        notifyChange(r, msg, null, false, true);
    }

    @ApplicationModuleListener
    void on(PlanChangeRequested e) {
        ServiceRequest r = open(e.ownerId(), e.ownerEmail(), e.ownerName(), ServiceRequest.Type.PLAN_CHANGE,
            "Plan change: " + e.fromPlan() + " → " + e.toPlan(), null, e.toPlan());
        String msg = e.paymentUrl() == null || e.paymentUrl().isBlank()
            ? "Plan change requested. We'll confirm the change by email."
            : "Plan change requested. Please complete your payment here; we'll switch your plan once it's received.";
        r.addMessage(RequestMessage.Author.SYSTEM, "HelloBizUSA", msg, blank(e.paymentUrl()));
        notifyChange(r, msg, blank(e.paymentUrl()), false, true);
    }

    @ApplicationModuleListener
    void on(BusinessClaimRequested e) {
        ServiceRequest r = open(e.ownerId(), e.ownerEmail(), e.ownerName(), ServiceRequest.Type.CLAIM,
            "Claim listing: " + e.businessName() + " (" + e.city() + ", " + e.state() + ")", e.businessId(), null);
        String msg = (e.message() == null || e.message().isBlank() ? "I own or manage this business." : e.message().strip())
            + "\n\nOur team will confirm ownership with you by phone or email.";
        r.addMessage(RequestMessage.Author.OWNER, e.ownerName(), msg, null);
        notifyChange(r, msg, null, false, true);
    }

    // ---------------- helpers ----------------
    private ServiceRequest open(UUID ownerId, String email, String name, ServiceRequest.Type type, String title, UUID subjectId, String payload) {
        String number = "HB-%d-%05d".formatted(Year.now().getValue(), repo.nextNumber());
        return repo.save(new ServiceRequest(number, ownerId, email, name, type, title, subjectId, payload));
    }

    private void complete(ServiceRequest r, String by, String msg, String link) {
        r.setStatus(ServiceRequest.Status.COMPLETED);
        r.setCompletionLink(link);
        r.addMessage(RequestMessage.Author.ADMIN, by, msg, link);
        notifyChange(r, msg, link, true, false);
    }

    private void notifyChange(ServiceRequest r, String message, String link, boolean byAdmin, boolean created) {
        events.publishEvent(new RequestUpdated(r.getId(), r.getNumber(), r.getOwnerId(), r.getContactEmail(), r.getTitle(),
            r.getStatus().name(), message, link, byAdmin, created));
    }

    private ServiceRequest owned(UUID ownerId, UUID id) {
        return repo.findById(id).filter(r -> ownerId.equals(r.getOwnerId())).orElseThrow(() -> ApiErrors.notFound("Request"));
    }

    private ServiceRequest find(UUID id) {
        return repo.findById(id).orElseThrow(() -> ApiErrors.notFound("Request"));
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private static String label(ServiceRequest.Status s) {
        return switch (s) {
            case SUBMITTED -> "Submitted";
            case IN_PROGRESS -> "In progress";
            case NEEDS_INFO -> "Needs your input";
            case COMPLETED -> "Completed";
            case CANCELLED -> "Cancelled";
        };
    }

    private RequestView view(ServiceRequest r, boolean withMessages) {
        List<MessageView> msgs = withMessages
            ? r.getMessages().stream().map(m -> new MessageView(m.getId(), m.getAuthor().name(), m.getAuthorName(), m.getBody(), m.getLink(), m.getCreatedAt())).toList()
            : List.of();
        return new RequestView(r.getId(), r.getNumber(), r.getType().name(), r.getTitle(), r.getStatus().name(), r.getSubjectId(),
            r.getContactEmail(), r.getContactName(), r.getOwnerId(), r.getCompletionLink(), r.getCreatedAt(), r.getUpdatedAt(),
            r.getCompletedAt(), msgs);
    }
}
