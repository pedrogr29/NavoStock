-- Solo para desarrollo local. Nunca uses estas contraseñas en producción.
CREATE DATABASE IF NOT EXISTS navostock_central CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ns_laesperanza CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'navostock'@'localhost' IDENTIFIED BY 'navostock';
GRANT ALL PRIVILEGES ON navostock_central.* TO 'navostock'@'localhost';
GRANT ALL PRIVILEGES ON ns_laesperanza.* TO 'navostock'@'localhost';
FLUSH PRIVILEGES;

-- La tabla tenants la crea Flyway al primer arranque. Si ya arrancaste una vez, registra el establecimiento:
-- (si aún no arrancas, arranca la aplicación, detenla, ejecuta este INSERT y vuelve a arrancarla)
-- INSERT INTO navostock_central.tenants (subdomain, business_name, db_url, db_username, db_password)
-- VALUES ('laesperanza', 'Abarrotes La Esperanza', 'jdbc:mysql://localhost:3306/ns_laesperanza',
--         'navostock', 'navostock');
