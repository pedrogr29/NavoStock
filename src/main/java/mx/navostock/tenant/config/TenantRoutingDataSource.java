package mx.navostock.tenant.config;

import mx.navostock.tenant.context.TenantContext;
import mx.navostock.tenant.model.TenantInfo;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/**
 * Dirige cada conexión a la base de datos del establecimiento de la solicitud.
 * Sin establecimiento (por ejemplo, al arrancar) usa la base central.
 */
public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    public TenantRoutingDataSource() {
        setLenientFallback(false);
    }

    @Override
    protected Object determineCurrentLookupKey() {
        TenantInfo tenant = TenantContext.get();
        return tenant == null ? null : tenant.subdomain();
    }
}
