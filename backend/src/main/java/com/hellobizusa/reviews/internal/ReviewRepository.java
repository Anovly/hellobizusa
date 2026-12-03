package com.hellobizusa.reviews.internal;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JDBC-based persistence for reviews (schema "reviews"). */
@Repository
class ReviewRepository {
    private final JdbcClient jdbc;

    ReviewRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    record Stats(long count, double average) {}
    record Row(UUID id, UUID businessId, int stars, Instant createdAt, boolean hidden) {}

    boolean isReviewable(UUID businessId) {
        return jdbc.sql("select reviewable from reviews.reviewable_business where business_id = :id")
            .param("id", businessId).query(Boolean.class).optional().orElse(false);
    }

    void upsertReviewable(UUID businessId, boolean reviewable) {
        jdbc.sql("""
            insert into reviews.reviewable_business (business_id, reviewable, updated_at) values (:id, :r, now())
            on conflict (business_id) do update set reviewable = excluded.reviewable, updated_at = now()
            """).param("id", businessId).param("r", reviewable).update();
    }

    /** One rating per device per business: a second rating replaces the first. Returns true if new. */
    boolean upsert(UUID businessId, int stars, String deviceHash, String ipHash) {
        Optional<UUID> existing = jdbc.sql("select id from reviews.review where business_id = :b and device_hash = :d")
            .param("b", businessId).param("d", deviceHash).query(UUID.class).optional();
        if (existing.isPresent()) {
            jdbc.sql("update reviews.review set stars = :s, updated_at = now() where id = :id")
                .param("s", stars).param("id", existing.get()).update();
            return false;
        }
        jdbc.sql("""
            insert into reviews.review (id, business_id, stars, device_hash, ip_hash, created_at, updated_at)
            values (:id, :b, :s, :d, :ip, now(), now())
            """).param("id", UUID.randomUUID()).param("b", businessId).param("s", stars)
            .param("d", deviceHash).param("ip", ipHash).update();
        return true;
    }

    long countTodayFromIp(String ipHash) {
        return jdbc.sql("select count(*) from reviews.review where ip_hash = :ip and created_at > now() - interval '1 day'")
            .param("ip", ipHash).query(Long.class).single();
    }

    Stats stats(UUID businessId) {
        return jdbc.sql("select count(*) as c, coalesce(avg(stars), 0) as a from reviews.review where business_id = :b and hidden = false")
            .param("b", businessId)
            .query((rs, n) -> new Stats(rs.getLong("c"), rs.getDouble("a"))).single();
    }

    Optional<Integer> myStars(UUID businessId, String deviceHash) {
        return jdbc.sql("select stars from reviews.review where business_id = :b and device_hash = :d and hidden = false")
            .param("b", businessId).param("d", deviceHash).query(Integer.class).optional();
    }

    long total() {
        return jdbc.sql("select count(*) from reviews.review where hidden = false").query(Long.class).single();
    }

    List<Row> recent(UUID businessIdOrNull, int limit) {
        String where = businessIdOrNull == null ? "" : "where business_id = :b";
        var spec = jdbc.sql("select id, business_id, stars, created_at, hidden from reviews.review " + where + " order by created_at desc limit :lim")
            .param("lim", limit);
        if (businessIdOrNull != null) spec = spec.param("b", businessIdOrNull);
        return spec.query((rs, n) -> new Row(rs.getObject("id", UUID.class), rs.getObject("business_id", UUID.class),
            rs.getInt("stars"), rs.getTimestamp("created_at").toInstant(), rs.getBoolean("hidden"))).list();
    }

    Optional<UUID> setHidden(UUID reviewId, boolean hidden) {
        jdbc.sql("update reviews.review set hidden = :h, updated_at = now() where id = :id").param("h", hidden).param("id", reviewId).update();
        return jdbc.sql("select business_id from reviews.review where id = :id").param("id", reviewId).query(UUID.class).optional();
    }
}
