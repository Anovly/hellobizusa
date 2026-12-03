package com.hellobizusa.requests.internal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "request_message", schema = "requests")
class RequestMessage {
    enum Author { OWNER, ADMIN, SYSTEM }

    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "request_id") private ServiceRequest request;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Author author;
    @Column(name = "author_name") private String authorName;
    @Column(nullable = false, columnDefinition = "text") private String body;
    private String link;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected RequestMessage() {}

    RequestMessage(ServiceRequest request, Author author, String authorName, String body, String link) {
        this.id = UUID.randomUUID();
        this.request = request;
        this.author = author;
        this.authorName = authorName;
        this.body = body;
        this.link = link;
        this.createdAt = Instant.now();
    }

    UUID getId() { return id; }
    Author getAuthor() { return author; }
    String getAuthorName() { return authorName; }
    String getBody() { return body; }
    String getLink() { return link; }
    Instant getCreatedAt() { return createdAt; }
}
