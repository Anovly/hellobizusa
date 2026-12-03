-- Indexes for the public pages. Small today, but they keep list pages fast as listings grow.

-- Default sort on results pages: published listings in a state, A to Z.
CREATE INDEX IF NOT EXISTS business_published_state_name
    ON directory.business (state, lower(city), name)
    WHERE status = 'PUBLISHED';

-- "Live cities" on the home page: published, non-online listings grouped by state and city.
CREATE INDEX IF NOT EXISTS business_live_cities
    ON directory.business (state, city)
    WHERE status = 'PUBLISHED' AND online = false;

-- "Newest" sort.
CREATE INDEX IF NOT EXISTS business_published_at
    ON directory.business (published_at DESC)
    WHERE status = 'PUBLISHED';

-- Live coupons for the "Deals" filter and cards.
CREATE INDEX IF NOT EXISTS coupon_business_active
    ON directory.coupon (business_id)
    WHERE active = true;
