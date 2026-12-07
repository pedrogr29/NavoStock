ALTER TABLE cash_sessions
    ADD COLUMN cash_sales DECIMAL(10, 2) NULL,
    ADD COLUMN expected_cash DECIMAL(10, 2) NULL,
    ADD COLUMN counted_cash DECIMAL(10, 2) NULL,
    ADD COLUMN difference_amount DECIMAL(10, 2) NULL;

CREATE INDEX ix_cash_sessions_status_closed ON cash_sessions (status, closed_at);
