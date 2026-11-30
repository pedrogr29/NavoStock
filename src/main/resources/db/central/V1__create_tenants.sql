CREATE TABLE tenants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subdomain VARCHAR(63) NOT NULL,
    business_name VARCHAR(120) NOT NULL,
    db_url VARCHAR(255) NOT NULL,
    db_username VARCHAR(80) NOT NULL,
    db_password VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_tenants_subdomain UNIQUE (subdomain)
);
