package com.hellobizusa.notifications.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_alert", schema = "notifications")
class AdminAlert {
    @Id private UUID id;
    @Column(nullable = false) private String kind;
    @Column(nullable = false) private String title;
    @Column(columnDefinition = "text") private String body;
    /** Where to open it in the admin portal, e.g. /admin/requests/{id} */
    private String link;
    @Column(name = "is_read") private boolean read;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected AdminAlert() {}

    AdminAlert(String kind, String title, String body, String link) {
        this.id = UUID.randomUUID();
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.link = link;
        this.createdAt = Instant.now();
    }

    UUID getId() { return id; }
    String getKind() { return kind; }
    String getTitle() { return title; }
    String getBody() { return body; }
    String getLink() { return link; }
    boolean isRead() { return read; }
    void markRead() { read = true; }
    Instant getCreatedAt() { return createdAt; }
}
