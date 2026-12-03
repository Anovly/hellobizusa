package com.hellobizusa.webdev.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "website_request", schema = "webdev")
class WebsiteRequest {
    enum Need { NEW_WEBSITE, IMPROVE_WEBSITE }

    @Id private UUID id;
    @Column(name = "owner_id") private UUID ownerId;
    @Column(name = "package_code", nullable = false) private String packageCode;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Need need;
    @Column(name = "business_name", nullable = false) private String businessName;
    @Column(name = "contact_name", nullable = false) private String contactName;
    @Column(nullable = false) private String email;
    private String phone;
    @Column(name = "current_website") private String currentWebsite;
    private Integer pages;
    @Column(columnDefinition = "text") private String notes;
    @Column(name = "business_type") private String businessType;
    private String city;
    private String state;
    @Column(name = "preferred_contact") private String preferredContact;
    private String timeline;
    @Column(nullable = false) private String status;
    @Column(name = "admin_notes", columnDefinition = "text") private String adminNotes;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected WebsiteRequest() {}

    WebsiteRequest(UUID ownerId, String packageCode, Need need, String businessName, String contactName, String email,
                   String phone, String currentWebsite, Integer pages, String notes) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.packageCode = packageCode;
        this.need = need;
        this.businessName = businessName;
        this.contactName = contactName;
        this.email = email;
        this.phone = phone;
        this.currentWebsite = currentWebsite;
        this.pages = pages;
        this.notes = notes;
        this.status = "NEW";
        this.createdAt = this.updatedAt = Instant.now();
    }

    /** Extra details from our own request form (they replace the old Kajabi form). */
    void details(String businessType, String city, String state, String preferredContact, String timeline) {
        this.businessType = businessType; this.city = city; this.state = state;
        this.preferredContact = preferredContact; this.timeline = timeline;
        this.updatedAt = Instant.now();
    }

    /** Admin corrections to what the person typed. */
    void correct(Need need, String businessName, String contactName, String email, String phone, String currentWebsite,
                 Integer pages, String notes) {
        this.need = need; this.businessName = businessName; this.contactName = contactName; this.email = email;
        this.phone = phone; this.currentWebsite = currentWebsite; this.pages = pages; this.notes = notes;
        this.updatedAt = Instant.now();
    }

    void setPackageCode(String code) { this.packageCode = code; this.updatedAt = Instant.now(); }
    void setStatus(String s) { this.status = s; this.updatedAt = Instant.now(); }
    void setAdminNotes(String n) { this.adminNotes = n; this.updatedAt = Instant.now(); }

    UUID getId() { return id; }
    UUID getOwnerId() { return ownerId; }
    String getPackageCode() { return packageCode; }
    Need getNeed() { return need; }
    String getBusinessName() { return businessName; }
    String getContactName() { return contactName; }
    String getEmail() { return email; }
    String getPhone() { return phone; }
    String getCurrentWebsite() { return currentWebsite; }
    Integer getPages() { return pages; }
    String getNotes() { return notes; }
    String getBusinessType() { return businessType; }
    String getCity() { return city; }
    String getState() { return state; }
    String getPreferredContact() { return preferredContact; }
    String getTimeline() { return timeline; }
    String getStatus() { return status; }
    String getAdminNotes() { return adminNotes; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }
}
