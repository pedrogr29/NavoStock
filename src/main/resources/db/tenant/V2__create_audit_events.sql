CREATE TABLE audit_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(40) NOT NULL,
    username VARCHAR(60) NOT NULL,
    detail VARCHAR(255) NOT NULL,
    occurred_at DATETIME(6) NOT NULL
);
