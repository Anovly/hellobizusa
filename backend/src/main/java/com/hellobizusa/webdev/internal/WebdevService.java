package com.hellobizusa.webdev.internal;

import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.WebsiteRequested;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebdevService {
    private final WebdevProperties props;
    private final WebsiteRequestRepository repo;
    private final IdentityApi identity;
    private final ApplicationEventPublisher events;

    WebdevService(WebdevProperties props, WebsiteRequestRepository repo, IdentityApi identity, ApplicationEventPublisher events) {
        this.props = props;
        this.repo = repo;
        this.identity = identity;
        this.events = events;
    }

    public static final List<String> STATUSES = List.of("NEW", "CONTACTED", "QUOTE_SENT", "DEPOSIT_PAID", "IN_PROGRESS",
        "WAITING_ON_CUSTOMER", "COMPLETED", "CANCELLED");
    private static final List<String> OPEN = List.of("NEW", "CONTACTED", "QUOTE_SENT", "DEPOSIT_PAID", "IN_PROGRESS", "WAITING_ON_CUSTOMER");

    public record RequestForm(String packageCode, String need, String businessName, String contactName, String email,
                              String phone, String currentWebsite, Integer pages, String notes,
                              String businessType, String city, String state, String preferredContact, String timeline) {}

    public record RequestView(UUID id, String packageCode, String packageName, String need, String businessName, String contactName,
                              String email, String phone, String currentWebsite, Integer pages, String notes,
                              String businessType, String city, String state, String preferredContact, String timeline,
                              String status, String adminNotes, Instant createdAt, Instant updatedAt,
                              String downPaymentUrl) {}

    public List<WebdevProperties.WebPackage> packages() {
        return props.packages() == null ? List.of() : props.packages();
    }

    /**
     * Saves the request and raises WebsiteRequested: the requests module opens a numbered portal
     * request and notifications alert the team. Signed-in owners must have fresh email + phone codes.
     */
    @Transactional
    public RequestView submit(UUID ownerIdOrNull, RequestForm f) {
        WebdevProperties.WebPackage pkg = packages().stream().filter(p -> p.code().equals(f.packageCode())).findFirst()
            .orElseThrow(() -> ApiErrors.badRequest("Please choose a package."));
        if (ownerIdOrNull != null) identity.requireRecentVerification(ownerIdOrNull);
        WebsiteRequest.Need need = "IMPROVE_WEBSITE".equals(f.need()) ? WebsiteRequest.Need.IMPROVE_WEBSITE : WebsiteRequest.Need.NEW_WEBSITE;
        if (need == WebsiteRequest.Need.IMPROVE_WEBSITE && (f.currentWebsite() == null || f.currentWebsite().isBlank()))
            throw ApiErrors.badRequest("Please add your current website address.");
        WebsiteRequest r = new WebsiteRequest(ownerIdOrNull, pkg.code(), need, f.businessName().trim(), f.contactName().trim(),
            f.email().trim().toLowerCase(), t(f.phone()), t(f.currentWebsite()), f.pages(), t(f.notes()));
        r.details(t(f.businessType()), t(f.city()), f.state() == null || f.state().isBlank() ? null : f.state().trim().toUpperCase(),
            t(f.preferredContact()), t(f.timeline()));
        r = repo.save(r);
        events.publishEvent(new WebsiteRequested(r.getId(), ownerIdOrNull, pkg.name(), r.getBusinessName(), r.getContactName(),
            r.getEmail(), r.getPhone(), need == WebsiteRequest.Need.NEW_WEBSITE ? "New website" : "Improve my website",
            notesFor(r)));
        return view(r);
    }

    @Transactional(readOnly = true)
    public List<RequestView> recent() {
        return repo.findTop200ByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    // ---------------- admin ----------------
    @Transactional(readOnly = true)
    public Page<RequestView> adminList(String status, String q, int page) {
        Specification<WebsiteRequest> spec = (r, qy, cb) -> cb.conjunction();
        if ("OPEN".equals(status)) spec = spec.and((r, qy, cb) -> r.get("status").in(OPEN));
        else if (status != null && STATUSES.contains(status)) spec = spec.and((r, qy, cb) -> cb.equal(r.get("status"), status));
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((r, qy, cb) -> cb.or(cb.like(cb.lower(r.get("businessName")), like), cb.like(cb.lower(r.get("contactName")), like),
                cb.like(cb.lower(r.get("email")), like)));
        }
        return repo.findAll(spec, PageRequest.of(Math.max(page, 0), 25, Sort.by(Sort.Direction.DESC, "createdAt"))).map(this::view);
    }

    @Transactional(readOnly = true)
    public RequestView adminGet(UUID id) { return view(find(id)); }

    @Transactional(readOnly = true)
    public long newCount() { return repo.countByStatus("NEW"); }

    /** Admin update: status, private notes, package, and corrections (a null form leaves the details as they are). */
    @Transactional
    public RequestView adminUpdate(UUID id, String status, String adminNotes, RequestForm corrected) {
        WebsiteRequest r = find(id);
        if (status != null) {
            if (!STATUSES.contains(status)) throw ApiErrors.badRequest("Unknown status: " + status);
            r.setStatus(status);
        }
        if (adminNotes != null) r.setAdminNotes(adminNotes.isBlank() ? null : adminNotes.strip());
        if (corrected != null) {
            if (corrected.packageCode() != null && !corrected.packageCode().equals(r.getPackageCode())) {
                packages().stream().filter(p -> p.code().equals(corrected.packageCode())).findFirst()
                    .orElseThrow(() -> ApiErrors.badRequest("Unknown package."));
                r.setPackageCode(corrected.packageCode());
            }
            if (t(corrected.businessName()) == null || t(corrected.contactName()) == null || t(corrected.email()) == null)
                throw ApiErrors.badRequest("Business name, contact name and email are required.");
            r.correct("IMPROVE_WEBSITE".equals(corrected.need()) ? WebsiteRequest.Need.IMPROVE_WEBSITE : WebsiteRequest.Need.NEW_WEBSITE,
                corrected.businessName().strip(), corrected.contactName().strip(), corrected.email().trim().toLowerCase(),
                t(corrected.phone()), t(corrected.currentWebsite()), corrected.pages(), t(corrected.notes()));
            r.details(t(corrected.businessType()), t(corrected.city()),
                corrected.state() == null || corrected.state().isBlank() ? null : corrected.state().trim().toUpperCase(),
                t(corrected.preferredContact()), t(corrected.timeline()));
        }
        return view(r);
    }

    private WebsiteRequest find(UUID id) { return repo.findById(id).orElseThrow(() -> ApiErrors.notFound("Website request")); }

    private static String t(String s) { return s == null || s.isBlank() ? null : s.strip(); }

    private static String notesFor(WebsiteRequest r) {
        StringBuilder s = new StringBuilder();
        if (r.getCurrentWebsite() != null) s.append("Current website: ").append(r.getCurrentWebsite()).append('\n');
        if (r.getPages() != null) s.append("Pages needed: ").append(r.getPages()).append('\n');
        if (r.getBusinessType() != null) s.append("Type of business: ").append(r.getBusinessType()).append('\n');
        if (r.getCity() != null || r.getState() != null)
            s.append("Location: ").append(r.getCity() == null ? "" : r.getCity()).append(r.getCity() != null && r.getState() != null ? ", " : "")
             .append(r.getState() == null ? "" : r.getState()).append('\n');
        if (r.getTimeline() != null) s.append("Timeline: ").append(r.getTimeline()).append('\n');
        if (r.getPreferredContact() != null) s.append("Preferred contact: ").append(r.getPreferredContact()).append('\n');
        if (r.getNotes() != null) s.append(r.getNotes());
        return s.toString().trim();
    }

    private RequestView view(WebsiteRequest r) {
        WebdevProperties.WebPackage pkg = packages().stream().filter(p -> p.code().equals(r.getPackageCode())).findFirst().orElse(null);
        String pay = pkg == null || pkg.contactOnly() || pkg.downPaymentUrl() == null || pkg.downPaymentUrl().isBlank() ? null : pkg.downPaymentUrl();
        return new RequestView(r.getId(), r.getPackageCode(), pkg == null ? r.getPackageCode() : pkg.name(), r.getNeed().name(),
            r.getBusinessName(), r.getContactName(), r.getEmail(), r.getPhone(), r.getCurrentWebsite(), r.getPages(), r.getNotes(),
            r.getBusinessType(), r.getCity(), r.getState(), r.getPreferredContact(), r.getTimeline(),
            r.getStatus(), r.getAdminNotes(), r.getCreatedAt(), r.getUpdatedAt(), pay);
    }
}
