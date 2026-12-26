CREATE SEQUENCE payos_order_code_seq START WITH 100000000 INCREMENT BY 1;

ALTER TABLE orders
    ADD COLUMN payos_order_code BIGINT,
    ADD CONSTRAINT uq_orders_payos_order_code UNIQUE (payos_order_code);

ALTER TABLE payments
    ADD COLUMN payment_link_id VARCHAR(100),
    ADD COLUMN checkout_url TEXT,
    ADD COLUMN qr_code TEXT,
    ADD COLUMN expires_at TIMESTAMPTZ;

ALTER TABLE refunds
    ADD COLUMN payout_reference_id VARCHAR(100),
    ADD COLUMN payout_id VARCHAR(100),
    ADD COLUMN bank_bin VARCHAR(16),
    ADD COLUMN bank_account_number VARCHAR(64),
    ADD COLUMN bank_account_name VARCHAR(255);

CREATE UNIQUE INDEX uq_refunds_payout_reference_id
    ON refunds (payout_reference_id) WHERE payout_reference_id IS NOT NULL;
CREATE UNIQUE INDEX uq_refunds_order_item ON refunds (order_item_id);

CREATE INDEX idx_payments_created_at ON payments (created_at DESC);
CREATE INDEX idx_refunds_status_created_at ON refunds (status, provider_completed_at DESC);
