package mx.navostock.tenant.model;

/**
 * Datos de conexión de un establecimiento registrado en la base central.
 */
public record TenantInfo(
        Long id,
        String subdomain,
        String businessName,
        String dbUrl,
        String dbUsername,
        String dbPassword) {
}
