package com.hellobizusa.directory.internal;

import com.hellobizusa.directory.DirectoryApi;
import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.events.Events.BusinessPublished;
import com.hellobizusa.shared.events.Events.ReviewStatsChanged;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public reads + the DirectoryApi other modules use. */
@Service
@Transactional(readOnly = true)
public class DirectoryService implements DirectoryApi {
    private final BusinessRepository repo;
    private final BusinessViews views;

    DirectoryService(BusinessRepository repo, BusinessViews views) {
        this.repo = repo;
        this.views = views;
    }

    public record SearchQuery(String state, String city, String dir, String category, String minority, String topic,
                              String q, String sort, int page, int size, boolean deals) {}

    public Page<BusinessViews.Card> search(SearchQuery s) {
        Sort sort = switch (s.sort() == null ? "" : s.sort()) {
            case "rating" -> Sort.by(Sort.Order.desc("reviewCount"), Sort.Order.desc("ratingAvg"), Sort.Order.asc("name"));
            case "newest" -> Sort.by(Sort.Order.desc("publishedAt"));
            case "za" -> Sort.by(Sort.Order.desc("name"));
            default -> Sort.by(Sort.Order.asc("name"));
        };
        int size = Math.min(Math.max(s.size(), 1), 60);
        var criteria = new BusinessSearch.Criteria(s.state(), s.city(), s.dir(), s.category(), s.minority(), s.topic(), s.q(), s.deals());
        return repo.findAll(BusinessSearch.of(criteria), PageRequest.of(Math.max(s.page(), 0), size, sort)).map(views::card);
    }

    /** Category counts for the tiles on the directory page. */
    public Map<String, Long> categoryCounts(String state, String city, String dir) {
        var criteria = new BusinessSearch.Criteria(state, city, dir, null, null, null, null, false);
        Map<String, Long> counts = new LinkedHashMap<>();
        repo.findAll(BusinessSearch.of(criteria)).forEach(b -> counts.merge(b.getCategory(), 1L, Long::sum));
        return counts;
    }

    public BusinessViews.Detail publicDetail(UUID id) {
        Business b = repo.findById(id).filter(Business::isPublished).orElseThrow(() -> ApiErrors.notFound("Business"));
        return views.detail(b, false);
    }

    /** Review totals arrive from the reviews module (no direct call between modules). */
    @ApplicationModuleListener   // already runs in its own transaction (REQUIRES_NEW); no extra @Transactional
    void on(ReviewStatsChanged e) {
        repo.findById(e.businessId()).ifPresent(b -> b.setRating(e.reviewCount(), e.averageRating()));
    }

    // ---- DirectoryApi ----
    @Override
    public Map<String, Long> countByStatus() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Business.Status s : Business.Status.values()) m.put(s.name(), 0L);
        for (Object[] row : repo.countGroupedByStatus()) m.put(((Business.Status) row[0]).name(), (Long) row[1]);
        return m;
    }

    @Override
    public long countPublished() { return repo.countByStatus(Business.Status.PUBLISHED); }

    @Override
    public Optional<BusinessRef> find(UUID id) {
        return repo.findById(id).map(b -> new BusinessRef(b.getId(), b.getName(), b.getCategory(), b.getCity(), b.getState(), b.isPublished()));
    }

    @Override
    public List<BusinessPublished> publishedSnapshots() {
        return repo.findByStatus(Business.Status.PUBLISHED).stream().map(views::snapshot).toList();
    }

    @Override
    public List<BusinessPublished> searchPublished(String state, String city, String category, String dir, String keyword, int limit) {
        var criteria = new BusinessSearch.Criteria(state, city, dir == null ? "all" : dir, category, null, null, keyword, false);
        var page = PageRequest.of(0, Math.min(Math.max(limit, 1), 10), Sort.by(Sort.Order.desc("reviewCount"), Sort.Order.asc("name")));
        return repo.findAll(BusinessSearch.of(criteria), page).map(views::snapshot).getContent();
    }

    @Override
    public Optional<BusinessPublished> publishedSnapshot(UUID businessId) {
        return repo.findById(businessId).filter(Business::isPublished).map(views::snapshot);
    }

    @Override
    public List<LiveCity> liveCities() {
        return repo.liveCities().stream().map(r -> new LiveCity((String) r[0], (String) r[1], (Long) r[2])).toList();
    }
}
