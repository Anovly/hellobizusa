package com.hellobizusa.assistant.internal;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.shared.events.Events.BusinessPublished;
import com.hellobizusa.shared.events.Events.BusinessUnpublished;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * RAG ingestion: keeps one document per published business in pgvector (assistant.business_knowledge).
 * Document id = business id, so re-publishing replaces the old version.
 */
@Component
public class BusinessKnowledgeIndexer {
    private static final Logger log = LoggerFactory.getLogger(BusinessKnowledgeIndexer.class);

    private final VectorStore vectorStore;
    private final DirectoryApi directory;
    private final JdbcClient jdbc;
    private final boolean reindexOnStartup;

    BusinessKnowledgeIndexer(VectorStore vectorStore, DirectoryApi directory, JdbcClient jdbc,
                             @Value("${hellobiz.assistant.reindex-on-startup:true}") boolean reindexOnStartup) {
        this.vectorStore = vectorStore;
        this.directory = directory;
        this.jdbc = jdbc;
        this.reindexOnStartup = reindexOnStartup;
    }

    @ApplicationModuleListener
    void on(BusinessPublished e) { upsert(List.of(e)); }

    @ApplicationModuleListener
    void on(BusinessUnpublished e) { vectorStore.delete(List.of(e.businessId().toString())); }

    /** First start (or empty index): embed every published listing, e.g. the seed data. */
    @Async
    @EventListener(ApplicationReadyEvent.class)
    void indexIfEmpty() {
        if (!reindexOnStartup) return;
        try {
            long count = jdbc.sql("select count(*) from assistant.business_knowledge").query(Long.class).single();
            if (count == 0) reindexAll();
        } catch (RuntimeException e) {
            log.warn("Skipping startup indexing: {}", e.getMessage());
        }
    }

    public int reindexAll() {
        List<BusinessPublished> all = directory.publishedSnapshots();
        upsert(all);
        log.info("Indexed {} published businesses for the AI assistant", all.size());
        return all.size();
    }

    private void upsert(List<BusinessPublished> items) {
        if (items.isEmpty()) return;
        vectorStore.delete(items.stream().map(b -> b.businessId().toString()).toList());
        vectorStore.add(items.stream().map(BusinessKnowledgeIndexer::toDocument).toList());
    }

    static Document toDocument(BusinessPublished b) {
        StringBuilder text = new StringBuilder()
            .append("businessId: ").append(b.businessId()).append('\n')
            .append("Name: ").append(b.name()).append('\n')
            .append("Category: ").append(b.category()).append(b.subtitle() == null ? "" : " (" + b.subtitle() + ")").append('\n')
            .append("Location: ").append(b.online() ? "Online, serves all states" : nz(b.area()) + ", " + b.city() + ", " + b.state()).append('\n');
        if (b.address() != null) text.append("Address: ").append(b.address()).append('\n');
        if (b.phone() != null) text.append("Phone: ").append(b.phone()).append('\n');
        if (b.website() != null) text.append("Website: ").append(b.website()).append('\n');
        if (b.womenOwned()) text.append("Ownership: woman-owned\n");
        if (b.minorityOwned() != null && !b.minorityOwned().isBlank()) text.append("Ownership: ").append(b.minorityOwned()).append('\n');
        if (b.description() != null) text.append("About: ").append(b.description()).append('\n');
        if (!b.tags().isEmpty()) text.append("Tags: ").append(String.join(", ", b.tags())).append('\n');
        if (!b.highlights().isEmpty()) text.append("Good to know: ").append(String.join("; ", b.highlights())).append('\n');
        b.coupons().forEach(c -> text.append("Coupon: ").append(c.title()).append(c.code() == null ? "" : " (code " + c.code() + ")").append('\n'));

        Map<String, Object> meta = new HashMap<>();
        meta.put("businessId", b.businessId().toString());
        meta.put("name", b.name());
        meta.put("state", b.state());
        meta.put("city", b.city());
        meta.put("category", b.category());
        meta.put("women", b.womenOwned());
        meta.put("minority", nz(b.minorityOwned()));
        meta.put("online", b.online());
        return new Document(b.businessId().toString(), text.toString(), meta);
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
