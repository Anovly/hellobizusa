package com.hellobizusa.notifications.internal;

import com.hellobizusa.shared.ApiErrors;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contact form messages: saved in Postgres, then the team is alerted. Admins list, view and update them. */
@Service
public class ContactMessageService {
    public static final List<String> STATUSES = List.of("NEW", "CONTACTED", "IN_PROGRESS", "WAITING_ON_CUSTOMER", "DONE", "CLOSED");
    private static final List<String> OPEN = List.of("NEW", "CONTACTED", "IN_PROGRESS", "WAITING_ON_CUSTOMER");

    private final ContactMessageRepository repo;
    private final NotificationService notifications;

    ContactMessageService(ContactMessageRepository repo, NotificationService notifications) {
        this.repo = repo;
        this.notifications = notifications;
    }

    /** Everything a person can type into the form (also what an admin can correct). */
    public record Fields(String topic, String name, String business, String businessType, String city, String state,
                         String businessWebsite, String email, String phone, String preferredContact, String bestTime,
                         String budget, String timeline, String message) {
        Fields clean() {
            return new Fields(t(topic), t(name), t(business), t(businessType), t(city), state == null || state.isBlank() ? null : state.trim().toUpperCase(),
                t(businessWebsite), email == null ? null : email.trim().toLowerCase(), t(phone), t(preferredContact), t(bestTime),
                t(budget), t(timeline), t(message));
        }
        private static String t(String s) { return s == null || s.isBlank() ? null : s.strip(); }
    }

    public record MessageView(UUID id, String kind, String topic, String name, String business, String businessType,
                              String city, String state, String businessWebsite, String email, String phone,
                              String preferredContact, String bestTime, String budget, String timeline, String message,
                              UUID aboutBusinessId, String status, String adminNotes, Instant createdAt, Instant updatedAt) {}

    @Transactional
    public MessageView submit(String kind, UUID aboutBusinessId, Fields raw) {
        Fields f = raw.clean();
        ContactMessage m = repo.save(new ContactMessage(f, kind, aboutBusinessId));
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Topic", f.topic());
        details.put("Type of business", f.businessType());
        details.put("Location", f.city() == null ? f.state() : f.state() == null ? f.city() : f.city() + ", " + f.state());
        details.put("Business website", f.businessWebsite());
        details.put("Preferred contact", switch (f.preferredContact() == null ? "" : f.preferredContact()) {
            case "CALL" -> "Phone call"; case "TEXT" -> "Text message"; case "EMAIL" -> "Email"; default -> null; });
        details.put("Best time to reach", f.bestTime());
        details.put("Budget", f.budget());
        details.put("Timeline", f.timeline());
        if (aboutBusinessId != null) details.put("About business page", "/admin/businesses/" + aboutBusinessId);
        notifications.contact(kind, f.name(), f.business(), f.email(), f.phone(), f.message(), "/admin/messages/" + m.getId(), details);
        return view(m);
    }

    @Transactional(readOnly = true)
    public Page<MessageView> adminList(String status, String q, int page) {
        Specification<ContactMessage> spec = (r, qy, cb) -> cb.conjunction();
        if ("OPEN".equals(status)) spec = spec.and((r, qy, cb) -> r.get("status").in(OPEN));
        else if (status != null && STATUSES.contains(status)) spec = spec.and((r, qy, cb) -> cb.equal(r.get("status"), status));
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((r, qy, cb) -> cb.or(cb.like(cb.lower(r.get("name")), like), cb.like(cb.lower(r.get("email")), like),
                cb.like(cb.lower(cb.coalesce(r.<String>get("business"), "")), like), cb.like(cb.lower(cb.coalesce(r.<String>get("topic"), "")), like)));
        }
        return repo.findAll(spec, PageRequest.of(Math.max(page, 0), 25, Sort.by(Sort.Direction.DESC, "createdAt"))).map(ContactMessageService::view);
    }

    @Transactional(readOnly = true)
    public MessageView adminGet(UUID id) { return view(find(id)); }

    @Transactional(readOnly = true)
    public long newCount() { return repo.countByStatus("NEW"); }

    /** Admin update: status, private notes, and corrections to what the person typed (any field left null stays as it is). */
    @Transactional
    public MessageView adminUpdate(UUID id, String status, String adminNotes, Fields corrected) {
        ContactMessage m = find(id);
        if (status != null) {
            if (!STATUSES.contains(status)) throw ApiErrors.badRequest("Unknown status: " + status);
            m.setStatus(status);
        }
        if (adminNotes != null) m.setAdminNotes(adminNotes.isBlank() ? null : adminNotes.strip());
        if (corrected != null) {
            Fields c = corrected.clean();
            if (c.name() == null || c.email() == null) throw ApiErrors.badRequest("Name and email are required.");
            m.apply(c);
        }
        return view(m);
    }

    private ContactMessage find(UUID id) { return repo.findById(id).orElseThrow(() -> ApiErrors.notFound("Message")); }

    private static MessageView view(ContactMessage m) {
        return new MessageView(m.getId(), m.getKind(), m.getTopic(), m.getName(), m.getBusiness(), m.getBusinessType(), m.getCity(),
            m.getState(), m.getBusinessWebsite(), m.getEmail(), m.getPhone(), m.getPreferredContact(), m.getBestTime(), m.getBudget(),
            m.getTimeline(), m.getMessage(), m.getAboutBusinessId(), m.getStatus(), m.getAdminNotes(), m.getCreatedAt(), m.getUpdatedAt());
    }
}
