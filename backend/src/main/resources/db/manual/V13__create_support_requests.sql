CREATE TABLE support_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    email VARCHAR(320) NOT NULL,
    topic VARCHAR(32) NOT NULL,
    message TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMPTZ,
    CONSTRAINT ck_support_requests_topic CHECK (topic IN ('COURSE', 'ACCOUNT', 'LEARNING', 'OTHER'))
);

CREATE INDEX idx_support_requests_created_at ON support_requests (created_at DESC);
