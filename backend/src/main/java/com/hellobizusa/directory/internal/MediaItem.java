package com.hellobizusa.directory.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_item", schema = "directory")
class MediaItem {
    enum Kind { IMAGE, VIDEO }

    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "business_id") private Business business;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Kind kind;
    @Column(name = "storage_key", nullable = false) private String storageKey;
    @Column(nullable = false) private String url;
    private String caption;
    @Column(name = "duration_seconds") private Integer durationSeconds;
    @Column(name = "size_bytes") private long sizeBytes;
    @Column(name = "sort_order") private int sortOrder;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected MediaItem() {}

    MediaItem(Business business, Kind kind, String storageKey, String url, String caption, Integer durationSeconds, long sizeBytes, int sortOrder) {
        this.id = UUID.randomUUID();
        this.business = business;
        this.kind = kind;
        this.storageKey = storageKey;
        this.url = url;
        this.caption = caption;
        this.durationSeconds = durationSeconds;
        this.sizeBytes = sizeBytes;
        this.sortOrder = sortOrder;
        this.createdAt = Instant.now();
    }

    UUID getId() { return id; }
    Kind getKind() { return kind; }
    String getStorageKey() { return storageKey; }
    String getUrl() { return url; }
    String getCaption() { return caption; }
    Integer getDurationSeconds() { return durationSeconds; }
    int getSortOrder() { return sortOrder; }
    void setSortOrder(int v) { sortOrder = v; }
    Instant getCreatedAt() { return createdAt; }
}
