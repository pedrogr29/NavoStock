CREATE TABLE store_settings (
    id BIGINT PRIMARY KEY,
    ticket_width_mm INT NOT NULL DEFAULT 80
);

INSERT INTO store_settings (id, ticket_width_mm) VALUES (1, 80);
