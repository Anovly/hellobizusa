-- Stripe billing: lets the Stripe webhook switch an owner's plan automatically.
ALTER TABLE identity.owner_account ADD COLUMN IF NOT EXISTS stripe_customer_id     VARCHAR(80);
ALTER TABLE identity.owner_account ADD COLUMN IF NOT EXISTS stripe_subscription_id VARCHAR(80);
ALTER TABLE identity.owner_account ADD COLUMN IF NOT EXISTS plan_paid_at           TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS ix_owner_account_stripe_sub ON identity.owner_account (stripe_subscription_id);

-- Every Stripe event we handled, so a repeated delivery is ignored and the team can see what happened.
CREATE TABLE IF NOT EXISTS identity.stripe_event (
    id          VARCHAR(80) PRIMARY KEY,           -- Stripe event id (evt_...)
    type        VARCHAR(80) NOT NULL,
    owner_id    UUID,
    result      VARCHAR(300) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
