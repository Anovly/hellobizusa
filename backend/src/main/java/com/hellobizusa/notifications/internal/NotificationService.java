package com.hellobizusa.notifications.internal;

import com.hellobizusa.shared.events.Events.BusinessContentChanged;
import com.hellobizusa.shared.events.Events.OwnerRegistered;
import com.hellobizusa.shared.events.Events.PasswordChanged;
import com.hellobizusa.shared.events.Events.RequestUpdated;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns events into alerts and emails:
 * - owner/visitor action  -> admin alert (portal bell) + email to the admin team
 * - team action           -> email to the owner with request number, status and link to their portal
 */
@Service
public class NotificationService {
    private final AdminAlertRepository alerts;
    private final EmailSender email;
    private final String adminEmails;
    private final String publicUrl;

    NotificationService(AdminAlertRepository alerts, EmailSender email,
                        @Value("${hellobiz.notifications.admin-emails:support@cofnets.com}") String adminEmails,
                        @Value("${hellobiz.public-url:http://localhost:5173}") String publicUrl) {
        this.alerts = alerts;
        this.email = email;
        this.adminEmails = adminEmails;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    public record AlertView(UUID id, String kind, String title, String body, String link, boolean read, Instant createdAt) {}

    @ApplicationModuleListener
    void on(OwnerRegistered e) {
        alertAdmins("owner", "New owner account: " + e.fullName(), e.email() + (e.phone() == null ? "" : " · " + e.phone()), "/admin/owners");
    }

    /** Security notice to the owner whenever their password changes. */
    @ApplicationModuleListener
    void on(PasswordChanged e) {
        email.send(e.email(), "Your HelloBizUSA password was changed",
            "Hi " + e.fullName() + ",\n\n"
            + (e.viaReset() ? "Your password was reset with codes sent to your email and phone. " : "Your password was changed from your account. ")
            + "You were signed out on your other devices.\n\n"
            + "If this wasn't you, reset your password now at " + publicUrl + "/forgot-password and tell us at " + publicUrl + "/contact.\n\n"
            + "HelloBizUSA");
    }

    @ApplicationModuleListener
    void on(BusinessContentChanged e) {
        alertAdmins("content-" + e.kind(), e.businessName() + ": " + e.kind().replace('-', ' '), e.summary(), "/admin/businesses/" + e.businessId());
    }

    @ApplicationModuleListener
    void on(RequestUpdated e) {
        if (e.byAdmin()) {
            String subject = "[" + e.requestNumber() + "] " + e.title() + " – " + statusLabel(e.status());
            String body = "Hello,\n\nThere's an update on your request " + e.requestNumber() + ":\n\n" + e.message()
                + (e.link() == null ? "" : "\n\nLink: " + e.link())
                + "\n\nStatus: " + statusLabel(e.status())
                + (e.ownerId() == null ? "\n\nReply to this email if you have questions."
                                       : "\n\nSee all details and reply in your portal: " + publicUrl + "/portal/requests/" + e.requestId());
            email.send(e.ownerEmail(), subject, body);
        } else {
            String title = (e.created() ? "New request " : "Owner replied on ") + e.requestNumber() + ": " + e.title();
            alertAdmins("request", title, e.message(), "/admin/requests/" + e.requestId());
        }
    }

    /** Public contact form and "Request your free AI Visibility Score". Saved first, then emailed. */
    @Transactional
    public void contact(String kind, String name, String business, String email, String phone, String message, String link,
                        java.util.Map<String, String> details) {
        boolean score = "SCORE".equals(kind);
        String topic = details == null ? null : details.get("Topic");
        String title = (score ? "Free AI Visibility Score request: " : "Contact" + (topic == null ? "" : " (" + topic + ")") + ": ")
            + (business == null || business.isBlank() ? name : business);
        StringBuilder body = new StringBuilder()
            .append("Name: ").append(name).append('\n')
            .append("Email: ").append(email).append('\n');
        if (phone != null && !phone.isBlank()) body.append("Phone: ").append(phone).append('\n');
        if (business != null && !business.isBlank()) body.append("Business: ").append(business).append('\n');
        if (details != null) details.forEach((k, v) -> { if (v != null && !v.isBlank()) body.append(k).append(": ").append(v).append('\n'); });
        if (message != null && !message.isBlank()) body.append('\n').append(message).append('\n');
        alerts.save(new AdminAlert(score ? "score" : "contact", title.length() > 480 ? title.substring(0, 480) : title, body.toString(), link));
        try {
            this.email.send(adminEmails, "[HelloBizUSA] " + title, body + "\nOpen in the admin portal: " + publicUrl + link);
        } catch (RuntimeException ex) {
            // The alert is already saved in the admin portal; don't fail the visitor's request.
        }
    }

    private void alertAdmins(String kind, String title, String body, String link) {
        alerts.save(new AdminAlert(kind, title, body, link));
        email.send(adminEmails, "[HelloBizUSA admin] " + title,
            (body == null ? "" : body) + "\n\nOpen in the admin portal: " + publicUrl + link);
    }

    private static String statusLabel(String s) {
        return switch (s) {
            case "SUBMITTED" -> "Submitted";
            case "IN_PROGRESS" -> "In progress";
            case "NEEDS_INFO" -> "Needs your input";
            case "COMPLETED" -> "Completed";
            case "CANCELLED" -> "Cancelled";
            default -> s;
        };
    }

    // ---- admin portal ----
    @Transactional(readOnly = true)
    public List<AlertView> list(boolean unreadOnly) {
        return (unreadOnly ? alerts.findTop100ByReadFalseOrderByCreatedAtDesc() : alerts.findTop100ByOrderByCreatedAtDesc())
            .stream().map(a -> new AlertView(a.getId(), a.getKind(), a.getTitle(), a.getBody(), a.getLink(), a.isRead(), a.getCreatedAt())).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() { return alerts.countByReadFalse(); }

    @Transactional
    public void markRead(UUID id) { alerts.findById(id).ifPresent(AdminAlert::markRead); }

    @Transactional
    public int markAllRead() { return alerts.markAllRead(); }
}
