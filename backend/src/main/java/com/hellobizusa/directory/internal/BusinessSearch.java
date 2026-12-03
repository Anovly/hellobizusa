package com.hellobizusa.directory.internal;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Builds the public search query: only PUBLISHED listings, filtered by place, directory, category and text. */
final class BusinessSearch {
    private BusinessSearch() {}

    /** dir = all | women | minority | online. Online listings show in every state. */
    record Criteria(String state, String city, String dir, String category, String minority, String topic, String q, boolean deals) {}

    static Specification<Business> of(Criteria c) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("status"), Business.Status.PUBLISHED));
            boolean online = "online".equals(c.dir());
            if (online) {
                p.add(cb.isTrue(root.get("online")));
            } else {
                p.add(cb.isFalse(root.get("online")));
                if (notBlank(c.state())) p.add(cb.equal(root.get("state"), c.state().toUpperCase()));
                if (notBlank(c.city())) p.add(cb.equal(cb.lower(root.get("city")), c.city().toLowerCase()));
            }
            if ("women".equals(c.dir())) p.add(cb.isTrue(root.get("womenOwned")));
            if ("minority".equals(c.dir())) p.add(cb.and(cb.isNotNull(root.get("minorityOwned")), cb.notEqual(root.get("minorityOwned"), "")));
            if (notBlank(c.minority())) p.add(cb.equal(root.get("minorityOwned"), c.minority()));
            if (notBlank(c.topic())) p.add(cb.equal(root.get("topic"), c.topic()));
            if (notBlank(c.category())) {
                if ("Food".equals(c.category())) p.add(root.get("category").in(DirectoryCatalog.FOOD));
                else p.add(cb.equal(root.get("category"), c.category()));
            }
            if (c.deals()) {                     // only businesses with a coupon that is live today
                LocalDate today = LocalDate.now();
                Subquery<UUID> sq = query.subquery(UUID.class);
                Root<Coupon> coupon = sq.from(Coupon.class);
                sq.select(coupon.get("id")).where(
                    cb.equal(coupon.get("business"), root),
                    cb.isTrue(coupon.get("active")),
                    cb.or(cb.isNull(coupon.get("startsOn")), cb.lessThanOrEqualTo(coupon.<LocalDate>get("startsOn"), today)),
                    cb.or(cb.isNull(coupon.get("endsOn")), cb.greaterThanOrEqualTo(coupon.<LocalDate>get("endsOn"), today)));
                p.add(cb.exists(sq));
            }
            if (notBlank(c.q())) {
                String like = "%" + c.q().trim().toLowerCase().replace("%", "").replace("_", "") + "%";
                p.add(cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("subtitle")), like),
                    cb.like(cb.lower(root.get("category")), like),
                    cb.like(cb.lower(root.get("area")), like),
                    cb.like(cb.lower(root.get("description")), like)));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
