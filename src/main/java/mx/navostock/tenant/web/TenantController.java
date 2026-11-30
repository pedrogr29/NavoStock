package mx.navostock.tenant.web;

import mx.navostock.tenant.context.TenantContext;
import mx.navostock.tenant.model.TenantInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Datos públicos del establecimiento, usados en la pantalla de inicio de sesión.
 */
@RestController
@RequestMapping("/api/v1/tenant")
public class TenantController {

    @GetMapping("/info")
    public TenantResponse info() {
        TenantInfo tenant = TenantContext.require();
        return new TenantResponse(tenant.subdomain(), tenant.businessName());
    }

    /**
     * Respuesta sin datos de conexión.
     */
    public record TenantResponse(String subdomain, String businessName) {
    }
}
