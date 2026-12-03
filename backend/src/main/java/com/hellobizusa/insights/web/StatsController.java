package com.hellobizusa.insights.web;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.identity.IdentityApi;
import com.hellobizusa.requests.RequestsApi;
import com.hellobizusa.reviews.ReviewsApi;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StatsController {
    private final DirectoryApi directory;
    private final IdentityApi identity;
    private final ReviewsApi reviews;
    private final RequestsApi requests;

    StatsController(DirectoryApi directory, IdentityApi identity, ReviewsApi reviews, RequestsApi requests) {
        this.directory = directory;
        this.identity = identity;
        this.reviews = reviews;
        this.requests = requests;
    }

    record PublicStats(long registeredBusinesses, long reviews, List<String> liveStates, List<DirectoryApi.LiveCity> liveCities) {}

    /** Shown on the home page: "X registered businesses", live states and cities. */
    // The home page asks for these on every visit; they change rarely, so keep them for a minute.
    private static final long STATS_TTL_MS = 60_000;
    private volatile PublicStats cachedStats;
    private volatile long cachedStatsAt;

    @GetMapping("/api/stats")
    PublicStats stats() {
        long now = System.currentTimeMillis();
        PublicStats cached = cachedStats;
        if (cached != null && now - cachedStatsAt < STATS_TTL_MS) return cached;
        List<DirectoryApi.LiveCity> cities = directory.liveCities();
        PublicStats fresh = new PublicStats(directory.countPublished(), reviews.totalReviews(),
            List.copyOf(new TreeSet<>(cities.stream().map(DirectoryApi.LiveCity::state).toList())), cities);
        cachedStats = fresh;
        cachedStatsAt = now;
        return fresh;
    }

    record AdminStats(Map<String, Long> businessesByStatus, long owners, long reviews, long openRequests) {}

    @GetMapping("/api/admin/stats")
    AdminStats admin() {
        return new AdminStats(directory.countByStatus(), identity.countOwners(), reviews.totalReviews(), requests.openCount());
    }
}
