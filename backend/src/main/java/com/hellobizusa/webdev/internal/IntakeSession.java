package com.hellobizusa.webdev.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Latest requirements + uploaded files for one Business Analyst chat. */
@Entity
@Table(name = "intake_session", schema = "webdev")
class IntakeSession {
    @Id @Column(name = "session_id") private String sessionId;
    @Column(name = "requirements_json", columnDefinition = "text") private String requirementsJson;
    @Column(name = "attachments", columnDefinition = "text") private String attachments = "";
    private int completeness;
    @Column(name = "website_request_id") private UUID websiteRequestId;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();

    protected IntakeSession() {}
    IntakeSession(String sessionId) { this.sessionId = sessionId; }

    String getRequirementsJson() { return requirementsJson; }
    void setRequirementsJson(String v, int completeness) { requirementsJson = v; this.completeness = completeness; updatedAt = Instant.now(); }
    String getAttachments() { return attachments; }
    void addAttachment(String url) { attachments = attachments.isBlank() ? url : attachments + "\n" + url; updatedAt = Instant.now(); }
    int attachmentCount() { return attachments.isBlank() ? 0 : attachments.split("\n").length; }
    int getCompleteness() { return completeness; }
    UUID getWebsiteRequestId() { return websiteRequestId; }
    void submitted(UUID id) { websiteRequestId = id; updatedAt = Instant.now(); }
}
