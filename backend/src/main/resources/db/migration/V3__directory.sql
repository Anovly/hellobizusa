CREATE TABLE directory.business (
    id                   uuid PRIMARY KEY,
    owner_id             uuid,                       -- identity.owner_account.id (no cross-schema FK on purpose)
    name                 varchar(255) NOT NULL,
    legal_name           varchar(255),
    registration_state   varchar(40),
    registration_number  varchar(60),
    entity_type          varchar(60),
    category             varchar(60)  NOT NULL,
    subtitle             varchar(255),
    description          text,
    address              varchar(255),
    city                 varchar(80)  NOT NULL,
    state                varchar(2)   NOT NULL,
    area                 varchar(80),
    phone                varchar(40),
    website              varchar(255),
    hours                varchar(300),
    women_owned          boolean      NOT NULL DEFAULT false,
    minority_owned       varchar(40),
    online               boolean      NOT NULL DEFAULT false,
    topic                varchar(40),
    art                  varchar(30),
    owner_note           varchar(255),
    tags                 text[]       NOT NULL DEFAULT '{}',
    highlights           text[]       NOT NULL DEFAULT '{}',
    source_url           varchar(500),
    source_name          varchar(120),
    status               varchar(20)  NOT NULL DEFAULT 'DRAFT',
    verification         varchar(20)  NOT NULL DEFAULT 'SOURCE_LISTED',
    review_note          varchar(1000),
    outreach_status      varchar(30)  NOT NULL DEFAULT 'NOT_CONTACTED',
    outreach_note        text,
    last_contacted_at    timestamptz,
    claim_owner_id       uuid,
    review_count         bigint       NOT NULL DEFAULT 0,
    rating_avg           double precision NOT NULL DEFAULT 0,
    created_at           timestamptz  NOT NULL DEFAULT now(),
    updated_at           timestamptz  NOT NULL DEFAULT now(),
    published_at         timestamptz
);
CREATE INDEX business_public_search ON directory.business (status, state, lower(city), category);
CREATE INDEX business_owner ON directory.business (owner_id);
CREATE INDEX business_name ON directory.business (lower(name));

CREATE TABLE directory.media_item (
    id                uuid PRIMARY KEY,
    business_id       uuid NOT NULL REFERENCES directory.business(id) ON DELETE CASCADE,
    kind              varchar(10)  NOT NULL,
    storage_key       varchar(500) NOT NULL,
    url               varchar(1000) NOT NULL,
    caption           varchar(255),
    duration_seconds  integer,
    size_bytes        bigint       NOT NULL DEFAULT 0,
    sort_order        integer      NOT NULL DEFAULT 0,
    created_at        timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX media_item_business ON directory.media_item (business_id, sort_order);

CREATE TABLE directory.coupon (
    id              uuid PRIMARY KEY,
    business_id     uuid NOT NULL REFERENCES directory.business(id) ON DELETE CASCADE,
    title           varchar(255) NOT NULL,
    details         text,
    code            varchar(30),
    discount_type   varchar(20)  NOT NULL,
    discount_value  numeric(10,2),
    starts_on       date,
    ends_on         date,
    active          boolean      NOT NULL DEFAULT true,
    created_at      timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX coupon_business ON directory.coupon (business_id);
