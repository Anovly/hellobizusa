CREATE TABLE webdev.website_request (
    id               uuid PRIMARY KEY,
    owner_id         uuid,
    package_code     varchar(30)  NOT NULL,
    need             varchar(30)  NOT NULL,
    business_name    varchar(255) NOT NULL,
    contact_name     varchar(255) NOT NULL,
    email            varchar(255) NOT NULL,
    phone            varchar(40),
    current_website  varchar(255),
    pages            integer,
    notes            text,
    created_at       timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE webdev.intake_session (
    session_id          varchar(64) PRIMARY KEY,
    requirements_json   text,
    attachments         text        NOT NULL DEFAULT '',
    completeness        integer     NOT NULL DEFAULT 0,
    website_request_id  uuid,
    updated_at          timestamptz NOT NULL DEFAULT now()
);

-- Readable request numbers: HB-2026-00001, HB-2026-00002, ...
CREATE SEQUENCE requests.request_number_seq START 1;

CREATE TABLE requests.service_request (
    id               uuid PRIMARY KEY,
    number           varchar(20)  NOT NULL UNIQUE,
    owner_id         uuid,
    contact_email    varchar(255) NOT NULL,
    contact_name     varchar(255),
    type             varchar(30)  NOT NULL,
    title            varchar(255) NOT NULL,
    subject_id       uuid,
    payload          varchar(255),
    status           varchar(20)  NOT NULL DEFAULT 'SUBMITTED',
    completion_link  varchar(1000),
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    completed_at     timestamptz
);
CREATE INDEX service_request_owner ON requests.service_request (owner_id, updated_at DESC);
CREATE INDEX service_request_status ON requests.service_request (status, updated_at DESC);
CREATE INDEX service_request_subject ON requests.service_request (type, subject_id);

CREATE TABLE requests.request_message (
    id           uuid PRIMARY KEY,
    request_id   uuid NOT NULL REFERENCES requests.service_request(id) ON DELETE CASCADE,
    author       varchar(10)  NOT NULL,
    author_name  varchar(255),
    body         text         NOT NULL,
    link         varchar(1000),
    created_at   timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX request_message_request ON requests.request_message (request_id, created_at);

CREATE TABLE notifications.admin_alert (
    id          uuid PRIMARY KEY,
    kind        varchar(60)  NOT NULL,
    title       varchar(500) NOT NULL,
    body        text,
    link        varchar(500),
    is_read     boolean      NOT NULL DEFAULT false,
    created_at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX admin_alert_unread ON notifications.admin_alert (is_read, created_at DESC);
