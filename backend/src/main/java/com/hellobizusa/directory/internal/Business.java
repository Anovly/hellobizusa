package com.hellobizusa.directory.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "business", schema = "directory")
class Business {
    enum Status { DRAFT, PENDING_REVIEW, PUBLISHED, REJECTED, SUSPENDED }
    /** Admin call/email list for listings our team added from public sources. */
    enum Outreach { NOT_CONTACTED, CONTACTED, VERIFIED_BY_PHONE, VERIFIED_BY_EMAIL, CLAIMED, DECLINED }
    /**
     * SOURCE_LISTED = added by our team from public sources (shown as "Not yet verified");
     * TEAM_CONFIRMED = our team confirmed the details with the owner by phone or email;
     * OWNER_VERIFIED = the owner claimed or registered it (email, phone and registration checked).
     */
    enum Verification { SOURCE_LISTED, TEAM_CONFIRMED, OWNER_VERIFIED }

    @Id private UUID id;
    @Column(name = "owner_id") private UUID ownerId;
    @Column(nullable = false) private String name;
    @Column(name = "legal_name") private String legalName;
    @Column(name = "registration_state") private String registrationState;
    @Column(name = "registration_number") private String registrationNumber;
    @Column(name = "entity_type") private String entityType;
    @Column(nullable = false) private String category;
    private String subtitle;
    @Column(columnDefinition = "text") private String description;
    private String address;
    @Column(nullable = false) private String city;
    @Column(nullable = false, length = 2) private String state;
    private String area;
    private String phone;
    private String website;
    private String hours;
    @Column(name = "women_owned") private boolean womenOwned;
    @Column(name = "minority_owned") private String minorityOwned;
    private boolean online;
    private String topic;
    private String art;
    @Column(name = "owner_note") private String ownerNote;
    @JdbcTypeCode(SqlTypes.ARRAY) @Column(columnDefinition = "text[]") private List<String> tags = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.ARRAY) @Column(columnDefinition = "text[]") private List<String> highlights = new ArrayList<>();
    @Column(name = "source_url") private String sourceUrl;
    @Column(name = "source_name") private String sourceName;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.DRAFT;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Verification verification = Verification.SOURCE_LISTED;
    @Column(name = "review_note") private String reviewNote;
    @Enumerated(EnumType.STRING) @Column(name = "outreach_status", nullable = false) private Outreach outreachStatus = Outreach.NOT_CONTACTED;
    @Column(name = "outreach_note", columnDefinition = "text") private String outreachNote;
    @Column(name = "last_contacted_at") private Instant lastContactedAt;
    @Column(name = "claim_owner_id") private UUID claimOwnerId;
    @Column(name = "review_count") private long reviewCount;
    @Column(name = "rating_avg") private double ratingAvg;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "published_at") private Instant publishedAt;

    @OneToMany(mappedBy = "business", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, createdAt ASC")
    private List<MediaItem> media = new ArrayList<>();

    @OneToMany(mappedBy = "business", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    private List<Coupon> coupons = new ArrayList<>();

    protected Business() {}

    Business(UUID ownerId) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.createdAt = this.updatedAt = Instant.now();
    }

    @PreUpdate void touch() { this.updatedAt = Instant.now(); }

    boolean isPublished() { return status == Status.PUBLISHED; }
    boolean ownedBy(UUID owner) { return ownerId != null && ownerId.equals(owner); }

    void publish() {
        status = Status.PUBLISHED; reviewNote = null;
        if (publishedAt == null) publishedAt = Instant.now();
        if (ownerId != null) verification = Verification.OWNER_VERIFIED;
    }

    // getters / setters (kept plain on purpose: this entity is only used inside the directory module)
    UUID getId() { return id; }
    UUID getOwnerId() { return ownerId; }
    String getName() { return name; } void setName(String v) { name = v; }
    String getLegalName() { return legalName; } void setLegalName(String v) { legalName = v; }
    String getRegistrationState() { return registrationState; } void setRegistrationState(String v) { registrationState = v; }
    String getRegistrationNumber() { return registrationNumber; } void setRegistrationNumber(String v) { registrationNumber = v; }
    String getEntityType() { return entityType; } void setEntityType(String v) { entityType = v; }
    String getCategory() { return category; } void setCategory(String v) { category = v; }
    String getSubtitle() { return subtitle; } void setSubtitle(String v) { subtitle = v; }
    String getDescription() { return description; } void setDescription(String v) { description = v; }
    String getAddress() { return address; } void setAddress(String v) { address = v; }
    String getCity() { return city; } void setCity(String v) { city = v; }
    String getState() { return state; } void setState(String v) { state = v; }
    String getArea() { return area; } void setArea(String v) { area = v; }
    String getPhone() { return phone; } void setPhone(String v) { phone = v; }
    String getWebsite() { return website; } void setWebsite(String v) { website = v; }
    String getHours() { return hours; } void setHours(String v) { hours = v; }
    boolean isWomenOwned() { return womenOwned; } void setWomenOwned(boolean v) { womenOwned = v; }
    String getMinorityOwned() { return minorityOwned; } void setMinorityOwned(String v) { minorityOwned = v; }
    boolean isOnline() { return online; } void setOnline(boolean v) { online = v; }
    String getTopic() { return topic; } void setTopic(String v) { topic = v; }
    String getArt() { return art; } void setArt(String v) { art = v; }
    String getOwnerNote() { return ownerNote; } void setOwnerNote(String v) { ownerNote = v; }
    List<String> getTags() { return tags; } void setTags(List<String> v) { tags = v == null ? new ArrayList<>() : new ArrayList<>(v); }
    List<String> getHighlights() { return highlights; } void setHighlights(List<String> v) { highlights = v == null ? new ArrayList<>() : new ArrayList<>(v); }
    String getSourceUrl() { return sourceUrl; } String getSourceName() { return sourceName; }
    void setSource(String name, String url) {
        sourceName = name == null || name.isBlank() ? null : name.trim();
        sourceUrl = url == null || url.isBlank() ? null : url.trim();
    }
    Outreach getOutreachStatus() { return outreachStatus; }
    String getOutreachNote() { return outreachNote; }
    Instant getLastContactedAt() { return lastContactedAt; }
    void logOutreach(Outreach status, String note) {
        outreachStatus = status;
        if ((status == Outreach.VERIFIED_BY_PHONE || status == Outreach.VERIFIED_BY_EMAIL) && verification == Verification.SOURCE_LISTED)
            verification = Verification.TEAM_CONFIRMED;
        if (note != null && !note.isBlank()) {
            String line = java.time.LocalDate.now() + " - " + status + ": " + note.strip();
            outreachNote = outreachNote == null ? line : outreachNote + "\n" + line;
        }
        lastContactedAt = Instant.now();
    }
    UUID getClaimOwnerId() { return claimOwnerId; }
    void requestClaim(UUID owner) { claimOwnerId = owner; }
    /** A declined claim frees the listing, but only if it is still this owner's pending claim. */
    void clearClaim(UUID owner) { if (owner != null && owner.equals(claimOwnerId)) claimOwnerId = null; }
    /** Admin approved the claim: the listing now belongs to this owner. */
    void assignOwner(UUID owner) {
        ownerId = owner; claimOwnerId = null; outreachStatus = Outreach.CLAIMED;
        if (status == Status.PUBLISHED) verification = Verification.OWNER_VERIFIED;
    }
    Status getStatus() { return status; } void setStatus(Status v) { status = v; }
    Verification getVerification() { return verification; }
    String getReviewNote() { return reviewNote; } void setReviewNote(String v) { reviewNote = v; }
    long getReviewCount() { return reviewCount; } double getRatingAvg() { return ratingAvg; }
    void setRating(long count, double avg) { reviewCount = count; ratingAvg = avg; }
    Instant getCreatedAt() { return createdAt; } Instant getUpdatedAt() { return updatedAt; } Instant getPublishedAt() { return publishedAt; }
    List<MediaItem> getMedia() { return media; }
    List<Coupon> getCoupons() { return coupons; }
}
