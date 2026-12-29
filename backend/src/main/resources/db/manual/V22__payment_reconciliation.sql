-- Keep the original provider order code when retrying an expired link.
ALTER TABLE payments ADD COLUMN provider_order_code BIGINT;
UPDATE payments p SET provider_order_code=o.payos_order_code FROM orders o WHERE p.order_id=o.id;
CREATE INDEX idx_payment_lookup ON payments(provider_order_code, payment_link_id);

CREATE TABLE payment_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_code BIGINT NOT NULL,
    link_id TEXT NOT NULL,
    reference TEXT NOT NULL,
    amount BIGINT NOT NULL,
    currency TEXT NOT NULL,
    reason TEXT NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (order_code, link_id, reference, reason, amount, currency)
);
