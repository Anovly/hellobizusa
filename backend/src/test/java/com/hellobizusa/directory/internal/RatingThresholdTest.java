package com.hellobizusa.directory.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hellobizusa.shared.AppProperties;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** "No reviews, no stars": the count always shows, the stars only from 3 reviews (configurable). */
class RatingThresholdTest {
    private final BusinessViews views = new BusinessViews(
        new AppProperties(null, null, null, new AppProperties.Reviews(3), null));

    @Test
    void noReviewsMeansNoStars() {
        Business b = new Business(UUID.randomUUID());
        var r = views.rating(b);
        assertThat(r.count()).isZero();
        assertThat(r.showStars()).isFalse();
        assertThat(r.average()).isNull();
    }

    @Test
    void belowThresholdShowsCountOnly() {
        Business b = new Business(UUID.randomUUID());
        b.setRating(2, 5.0);
        var r = views.rating(b);
        assertThat(r.count()).isEqualTo(2);
        assertThat(r.showStars()).isFalse();
        assertThat(r.average()).isNull();
    }

    @Test
    void atThresholdShowsRoundedAverage() {
        Business b = new Business(UUID.randomUUID());
        b.setRating(3, 4.666);
        var r = views.rating(b);
        assertThat(r.showStars()).isTrue();
        assertThat(r.average()).isEqualTo(4.7);
    }
}
