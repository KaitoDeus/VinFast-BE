-- V9: Online payment transactions (VNPay / MoMo / Stripe + local sandbox webhook flow)

ALTER TABLE invoices ALTER COLUMN amount TYPE NUMERIC(15,2);
ALTER TABLE pre_orders ALTER COLUMN deposit_amount TYPE NUMERIC(15,2);

CREATE TABLE IF NOT EXISTS payment_transactions (
    id BIGSERIAL PRIMARY KEY,
    txn_ref VARCHAR(80) NOT NULL UNIQUE,
    gateway VARCHAR(20) NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id BIGINT NOT NULL,
    target_code VARCHAR(60),
    amount NUMERIC(15,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    gateway_txn_id VARCHAR(120),
    payment_url TEXT,
    signature_valid BOOLEAN,
    sandbox_mode BOOLEAN NOT NULL DEFAULT TRUE,
    raw_callback TEXT,
    created_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payment_txn_target ON payment_transactions (target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_payment_txn_status ON payment_transactions (status);
