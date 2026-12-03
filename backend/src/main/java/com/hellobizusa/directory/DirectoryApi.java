package com.hellobizusa.directory;

import com.hellobizusa.shared.events.Events.BusinessPublished;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What other modules may ask the directory. */
public interface DirectoryApi {
    Map<String, Long> countByStatus();
    long countPublished();
    Optional<BusinessRef> find(UUID businessId);
    /** Snapshots of every published business (used to rebuild the AI index). */
    List<BusinessPublished> publishedSnapshots();
    /** Cities that have at least one published listing. */
    List<LiveCity> liveCities();
    /** Published listings matching simple filters (used by the AI assistant's tools). */
    List<BusinessPublished> searchPublished(String state, String city, String category, String dir, String keyword, int limit);
    Optional<BusinessPublished> publishedSnapshot(UUID businessId);

    record BusinessRef(UUID id, String name, String category, String city, String state, boolean published) {}
    record LiveCity(String state, String city, long listings) {}
}
