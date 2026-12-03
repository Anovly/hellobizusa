-- When the password last changed. Tokens issued before this moment are rejected,
-- which signs the account out on every other device.
ALTER TABLE identity.owner_account ADD COLUMN password_changed_at timestamptz;
