package com.hellobizusa.notifications.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A message sent with the Contact form (or the free AI Visibility Score form). */
@Entity
@Table(name = "contact_message", schema = "notifications")
class ContactMessage {
    @Id private UUID id;
    @Column(nullable = false) private String kind;
    private String topic;
    @Column(nullable = false) private String name;
    private String business;
    @Column(name = "business_type") private String businessType;
    private String city;
    private String state;
    @Column(name = "business_website") private String businessWebsite;
    @Column(nullable = false) private String email;
    private String phone;
    @Column(name = "preferred_contact") private String preferredContact;
    @Column(name = "best_time") private String bestTime;
    private String budget;
    private String timeline;
    @Column(columnDefinition = "text") private String message;
    @Column(name = "about_business_id") private UUID aboutBusinessId;
    @Column(nullable = false) private String status;
    @Column(name = "admin_notes", columnDefinition = "text") private String adminNotes;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected ContactMessage() {}

    ContactMessage(ContactMessageService.Fields f, String kind, UUID aboutBusinessId) {
        this.id = UUID.randomUUID();
        this.kind = kind;
        this.aboutBusinessId = aboutBusinessId;
        this.status = "NEW";
        this.createdAt = this.updatedAt = Instant.now();
        apply(f);
    }

    void apply(ContactMessageService.Fields f) {
        topic = f.topic(); name = f.name(); business = f.business(); businessType = f.businessType();
        city = f.city(); state = f.state(); businessWebsite = f.businessWebsite(); email = f.email(); phone = f.phone();
        preferredContact = f.preferredContact(); bestTime = f.bestTime(); budget = f.budget(); timeline = f.timeline();
        message = f.message();
        updatedAt = Instant.now();
    }

    void setStatus(String s) { status = s; updatedAt = Instant.now(); }
    void setAdminNotes(String n) { adminNotes = n; updatedAt = Instant.now(); }

    UUID getId() { return id; }
    String getKind() { return kind; }
    String getTopic() { return topic; }
    String getName() { return name; }
    String getBusiness() { return business; }
    String getBusinessType() { return businessType; }
    String getCity() { return city; }
    String getState() { return state; }
    String getBusinessWebsite() { return businessWebsite; }
    String getEmail() { return email; }
    String getPhone() { return phone; }
    String getPreferredContact() { return preferredContact; }
    String getBestTime() { return bestTime; }
    String getBudget() { return budget; }
    String getTimeline() { return timeline; }
    String getMessage() { return message; }
    UUID getAboutBusinessId() { return aboutBusinessId; }
    String getStatus() { return status; }
    String getAdminNotes() { return adminNotes; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }
}
