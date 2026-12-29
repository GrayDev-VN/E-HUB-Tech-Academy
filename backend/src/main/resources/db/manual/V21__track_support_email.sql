-- Existing requests have no delivery history. Never enqueue them automatically.
ALTER TABLE support_requests
    ADD COLUMN email_status VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
    ADD COLUMN email_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN email_last_attempt_at TIMESTAMPTZ,
    ADD COLUMN email_next_attempt_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_support_email_status CHECK (
        email_status IN ('UNKNOWN', 'PENDING', 'SENDING', 'RETRYING', 'ACCEPTED', 'FAILED')
    ),
    ADD CONSTRAINT ck_support_email_attempts CHECK (email_attempts >= 0);

CREATE INDEX idx_support_email_due ON support_requests (email_next_attempt_at)
    WHERE email_next_attempt_at IS NOT NULL;
