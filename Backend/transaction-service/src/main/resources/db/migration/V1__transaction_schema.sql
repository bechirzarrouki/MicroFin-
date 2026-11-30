CREATE TABLE transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference VARCHAR(100) NOT NULL UNIQUE,
    merchant_id BIGINT NOT NULL,
    wallet_id BIGINT NOT NULL,
    customer_phone VARCHAR(40),
    amount DECIMAL(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    channel VARCHAR(16) NOT NULL,
    status VARCHAR(20) NOT NULL,
    fraud_decision VARCHAR(16),
    failure_reason VARCHAR(255),
    created_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6)
);
CREATE INDEX idx_transactions_merchant ON transactions(merchant_id);
CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id BIGINT NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(16) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_refund_transaction FOREIGN KEY (transaction_id) REFERENCES transactions(id)
);
