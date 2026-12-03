-- Our own forms (no Kajabi): every submission is stored here, admins view and update it.

CREATE TABLE notifications.contact_message (
    id                 uuid PRIMARY KEY,
    kind               varchar(20)  NOT NULL,            -- CONTACT or SCORE
    topic              varchar(80),
    name               varchar(120) NOT NULL,
    business           varchar(140),
    business_type      varchar(80),
    city               varchar(80),
    state              varchar(2),
    business_website   varchar(200),
    email              varchar(200) NOT NULL,
    phone              varchar(40),
    preferred_contact  varchar(10),
    best_time          varchar(80),
    budget             varchar(40),
    timeline           varchar(40),
    message            text,
    about_business_id  uuid,
    status             varchar(20)  NOT NULL DEFAULT 'NEW',
    admin_notes        text,
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX contact_message_status_created ON notifications.contact_message (status, created_at DESC);

ALTER TABLE webdev.website_request
    ADD COLUMN business_type     varchar(80),
    ADD COLUMN city              varchar(80),
    ADD COLUMN state             varchar(2),
    ADD COLUMN preferred_contact varchar(10),
    ADD COLUMN timeline          varchar(40),
    ADD COLUMN status            varchar(20) NOT NULL DEFAULT 'NEW',
    ADD COLUMN admin_notes       text,
    ADD COLUMN updated_at        timestamptz NOT NULL DEFAULT now();
CREATE INDEX website_request_status_created ON webdev.website_request (status, created_at DESC);
