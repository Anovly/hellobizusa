package com.hellobizusa.directory.web;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.directory.internal.BusinessViews;
import com.hellobizusa.directory.internal.DirectoryCatalog;
import com.hellobizusa.directory.internal.DirectoryService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/** Public browsing: search, business page, categories and live cities. */
@RestController
@RequestMapping("/api/businesses")
class PublicBusinessController {
    private final DirectoryService directory;

    PublicBusinessController(DirectoryService directory) { this.directory = directory; }

    @GetMapping
    Page<BusinessViews.Card> search(@RequestParam(required = false) String state,
                                    @RequestParam(required = false) String city,
                                    @RequestParam(defaultValue = "all") String dir,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String minority,
                                    @RequestParam(required = false) String topic,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "az") String sort,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "24") int size,
                                    @RequestParam(defaultValue = "false") boolean deals) {
        return directory.search(new DirectoryService.SearchQuery(state, city, dir, category, minority, topic, q, sort, page, size, deals));
    }

    @GetMapping("/{id}")
    BusinessViews.Detail detail(@PathVariable UUID id) {
        return directory.publicDetail(id);
    }

    @GetMapping("/category-counts")
    Map<String, Long> categoryCounts(@RequestParam(required = false) String state,
                                     @RequestParam(required = false) String city,
                                     @RequestParam(defaultValue = "all") String dir) {
        return directory.categoryCounts(state, city, dir);
    }

    // Same list on every page load; refresh it at most once a minute.
    private volatile List<DirectoryApi.LiveCity> cachedCities;
    private volatile long cachedCitiesAt;

    @GetMapping("/live-cities")
    List<DirectoryApi.LiveCity> liveCities() {
        long now = System.currentTimeMillis();
        List<DirectoryApi.LiveCity> cached = cachedCities;
        if (cached != null && now - cachedCitiesAt < 60_000) return cached;
        List<DirectoryApi.LiveCity> fresh = List.copyOf(directory.liveCities());
        cachedCities = fresh;
        cachedCitiesAt = now;
        return fresh;
    }

    record Catalog(List<String> categories, List<String> food, List<String> minorityLabels, List<String> onlineTopics) {}

    @GetMapping("/catalog")
    Catalog catalog() {
        return new Catalog(DirectoryCatalog.CATEGORIES, DirectoryCatalog.FOOD, DirectoryCatalog.MINORITY_LABELS, DirectoryCatalog.ONLINE_TOPICS);
    }
}
