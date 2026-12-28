BEGIN;

ALTER TABLE users
    ADD COLUMN pending_email VARCHAR(320),
    ADD COLUMN pending_email_verification_hash VARCHAR(64),
    ADD COLUMN pending_email_verification_expires_at TIMESTAMPTZ;

CREATE UNIQUE INDEX uq_users_pending_email_verification_hash
    ON users (pending_email_verification_hash)
    WHERE pending_email_verification_hash IS NOT NULL;

COMMIT;
