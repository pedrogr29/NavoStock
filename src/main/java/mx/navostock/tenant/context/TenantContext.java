package mx.navostock.tenant.context;

import mx.navostock.tenant.model.TenantInfo;

/**
 * Guarda el establecimiento de la solicitud en curso para el hilo actual.
 */
public final class TenantContext {

    private static final ThreadLocal<TenantInfo> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(TenantInfo tenant) {
        CURRENT.set(tenant);
    }

    public static TenantInfo get() {
        return CURRENT.get();
    }

    /**
     * Devuelve el establecimiento actual o falla si la solicitud no tiene uno.
     */
    public static TenantInfo require() {
        TenantInfo tenant = CURRENT.get();
        if (tenant == null) {
            throw new IllegalStateException("La solicitud no tiene un establecimiento asignado");
        }
        return tenant;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
