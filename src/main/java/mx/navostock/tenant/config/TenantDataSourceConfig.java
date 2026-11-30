package mx.navostock.tenant.config;

import com.zaxxer.hikari.HikariDataSource;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import mx.navostock.tenant.context.TenantRegistry;
import mx.navostock.tenant.model.TenantInfo;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Crea la conexión a la base central y una conexión por cada establecimiento activo.
 * Aplica las migraciones de Flyway de cada base al arrancar.
 */
@Configuration
public class TenantDataSourceConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(TenantDataSourceConfig.class);
    private static final String TENANTS_QUERY = "SELECT id, subdomain, business_name, db_url, db_username, "
            + "db_password FROM tenants WHERE active = TRUE";

    @Bean
    public HikariDataSource centralDataSource(
            @Value("${navostock.central.url}") String url,
            @Value("${navostock.central.username}") String username,
            @Value("${navostock.central.password}") String password) {
        HikariDataSource dataSource = createPool("central", url, username, password);
        migrate(dataSource, "classpath:db/central");
        return dataSource;
    }

    @Bean
    @Primary
    public DataSource dataSource(HikariDataSource centralDataSource, TenantRegistry tenantRegistry) {
        Map<Object, Object> targets = new HashMap<>();
        for (TenantInfo tenant : loadTenants(centralDataSource)) {
            HikariDataSource tenantDataSource = createPool(tenant.subdomain(), tenant.dbUrl(),
                    tenant.dbUsername(), tenant.dbPassword());
            migrate(tenantDataSource, "classpath:db/tenant");
            targets.put(tenant.subdomain(), tenantDataSource);
            tenantRegistry.register(tenant);
            LOGGER.info("Establecimiento listo: {}", tenant.subdomain());
        }
        TenantRoutingDataSource routing = new TenantRoutingDataSource();
        routing.setTargetDataSources(targets);
        routing.setDefaultTargetDataSource(centralDataSource);
        routing.afterPropertiesSet();
        return routing;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    private static List<TenantInfo> loadTenants(DataSource centralDataSource) {
        JdbcTemplate jdbc = new JdbcTemplate(centralDataSource);
        return jdbc.query(TENANTS_QUERY, (row, rowNumber) -> new TenantInfo(
                row.getLong("id"),
                row.getString("subdomain"),
                row.getString("business_name"),
                row.getString("db_url"),
                row.getString("db_username"),
                row.getString("db_password")));
    }

    private static HikariDataSource createPool(String name, String url, String username, String password) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setPoolName("navostock-" + name);
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setMaximumPoolSize(5);
        return dataSource;
    }

    private static void migrate(DataSource dataSource, String location) {
        Flyway.configure()
                .dataSource(dataSource)
                .locations(location)
                .load()
                .migrate();
    }
}
