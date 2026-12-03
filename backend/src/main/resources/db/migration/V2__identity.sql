CREATE TABLE identity.owner_account (
    id              uuid PRIMARY KEY,
    email           varchar(255) NOT NULL,
    password_hash   varchar(255) NOT NULL,
    full_name       varchar(255) NOT NULL,
    phone           varchar(40),
    role            varchar(20)  NOT NULL DEFAULT 'OWNER',
    plan            varchar(20)  NOT NULL DEFAULT 'FREE',
    email_verified  boolean      NOT NULL DEFAULT false,
    phone_verified  boolean      NOT NULL DEFAULT false,
    email_code_at   timestamptz,
    phone_code_at   timestamptz,
    created_at      timestamptz  NOT NULL DEFAULT now(),
    last_login_at   timestamptz
);
CREATE UNIQUE INDEX owner_account_email_uq ON identity.owner_account (lower(email));

CREATE TABLE identity.verification_code (
    id          uuid PRIMARY KEY,
    owner_id    uuid NOT NULL REFERENCES identity.owner_account(id) ON DELETE CASCADE,
    channel     varchar(10)  NOT NULL,
    code_hash   varchar(64)  NOT NULL,
    expires_at  timestamptz  NOT NULL,
    attempts    integer      NOT NULL DEFAULT 0,
    used_at     timestamptz
);
CREATE INDEX verification_code_lookup ON identity.verification_code (owner_id, channel, expires_at DESC);
