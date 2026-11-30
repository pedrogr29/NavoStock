package mx.navostock.tenant.context;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import mx.navostock.tenant.model.TenantInfo;
import org.springframework.stereotype.Component;

/**
 * Establecimientos activos, indexados por su subdominio.
 */
@Component
public class TenantRegistry {

    private final Map<String, TenantInfo> tenantsBySubdomain = new ConcurrentHashMap<>();

    public void register(TenantInfo tenant) {
        tenantsBySubdomain.put(normalize(tenant.subdomain()), tenant);
    }

    public Optional<TenantInfo> findBySubdomain(String subdomain) {
        if (subdomain == null || subdomain.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(tenantsBySubdomain.get(normalize(subdomain)));
    }

    public Collection<TenantInfo> findAll() {
        return List.copyOf(tenantsBySubdomain.values());
    }

    private static String normalize(String subdomain) {
        return subdomain.trim().toLowerCase(Locale.ROOT);
    }
}
