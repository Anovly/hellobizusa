CREATE TABLE reviews.reviewable_business (
    business_id  uuid PRIMARY KEY,
    reviewable   boolean     NOT NULL DEFAULT true,
    updated_at   timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE reviews.review (
    id           uuid PRIMARY KEY,
    business_id  uuid        NOT NULL,
    stars        smallint    NOT NULL CHECK (stars BETWEEN 1 AND 5),
    device_hash  varchar(64) NOT NULL,
    ip_hash      varchar(64) NOT NULL,
    hidden       boolean     NOT NULL DEFAULT false,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT one_rating_per_device UNIQUE (business_id, device_hash)
);
CREATE INDEX review_business ON reviews.review (business_id) WHERE hidden = false;
CREATE INDEX review_ip_day ON reviews.review (ip_hash, created_at);
