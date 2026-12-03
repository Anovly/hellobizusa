package com.hellobizusa.requests.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "service_request", schema = "requests")
class ServiceRequest {
    enum Type { LISTING_REVIEW, UPDATE_REQUEST, WEBSITE_BUILD, PLAN_CHANGE, CLAIM, GENERAL }
    enum Status { SUBMITTED, IN_PROGRESS, NEEDS_INFO, COMPLETED, CANCELLED }

    @Id private UUID id;
    @Column(nullable = false, unique = true) private String number;
    @Column(name = "owner_id") private UUID ownerId;
    @Column(name = "contact_email", nullable = false) private String contactEmail;
    @Column(name = "contact_name") private String contactName;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Type type;
    @Column(nullable = false) private String title;
    @Column(name = "subject_id") private UUID subjectId;
    /** Extra data for the action an admin approves, e.g. the target plan. */
    private String payload;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.SUBMITTED;
    @Column(name = "completion_link") private String completionLink;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "completed_at") private Instant completedAt;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<RequestMessage> messages = new ArrayList<>();

    protected ServiceRequest() {}

    ServiceRequest(String number, UUID ownerId, String contactEmail, String contactName, Type type, String title, UUID subjectId, String payload) {
        this.id = UUID.randomUUID();
        this.number = number;
        this.ownerId = ownerId;
        this.contactEmail = contactEmail;
        this.contactName = contactName;
        this.type = type;
        this.title = title;
        this.subjectId = subjectId;
        this.payload = payload;
        this.createdAt = this.updatedAt = Instant.now();
    }

    RequestMessage addMessage(RequestMessage.Author author, String authorName, String body, String link) {
        RequestMessage m = new RequestMessage(this, author, authorName, body, link);
        messages.add(m);
        updatedAt = Instant.now();
        return m;
    }

    void setStatus(Status s) {
        status = s;
        updatedAt = Instant.now();
        if (s == Status.COMPLETED) completedAt = updatedAt;
    }

    boolean isOpen() { return status != Status.COMPLETED && status != Status.CANCELLED; }

    UUID getId() { return id; }
    String getNumber() { return number; }
    UUID getOwnerId() { return ownerId; }
    String getContactEmail() { return contactEmail; }
    String getContactName() { return contactName; }
    Type getType() { return type; }
    String getTitle() { return title; }
    UUID getSubjectId() { return subjectId; }
    String getPayload() { return payload; }
    Status getStatus() { return status; }
    String getCompletionLink() { return completionLink; }
    void setCompletionLink(String l) { completionLink = l; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }
    Instant getCompletedAt() { return completedAt; }
    List<RequestMessage> getMessages() { return messages; }
}
