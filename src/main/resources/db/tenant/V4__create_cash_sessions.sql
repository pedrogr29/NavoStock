CREATE TABLE cash_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cashier_id BIGINT NOT NULL,
    register_number INT NOT NULL,
    initial_cash DECIMAL(10, 2) NOT NULL,
    opened_at DATETIME(6) NOT NULL,
    closed_at DATETIME(6) NULL,
    status VARCHAR(10) NOT NULL,
    CONSTRAINT fk_cash_sessions_cashier FOREIGN KEY (cashier_id) REFERENCES users (id)
);

CREATE INDEX ix_cash_sessions_cashier_status ON cash_sessions (cashier_id, status);
