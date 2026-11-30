package mx.navostock.tenant.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import mx.navostock.tenant.context.TenantContext;
import mx.navostock.tenant.context.TenantRegistry;
import mx.navostock.tenant.model.TenantInfo;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resuelve el establecimiento a partir del subdominio (laesperanza.navostock.com) antes de la seguridad.
 * El establecimiento nunca se toma de parámetros ni encabezados que el usuario pueda modificar.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantFilter extends OncePerRequestFilter {

    /** Atributo de sesión con el subdominio en el que el usuario inició sesión. */
    public static final String SESSION_TENANT = "navostock.tenant";

    private final TenantRegistry tenantRegistry;

    public TenantFilter(TenantRegistry tenantRegistry) {
        this.tenantRegistry = tenantRegistry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String subdomain = extractSubdomain(request.getServerName());
        Optional<TenantInfo> tenant = tenantRegistry.findBySubdomain(subdomain);
        if (tenant.isEmpty()) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, "TENANT_NOT_FOUND",
                    "El establecimiento no existe.");
            return;
        }
        if (belongsToAnotherTenant(request, tenant.get())) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "ACCESS_DENIED",
                    "No tienes acceso a este establecimiento.");
            return;
        }
        TenantContext.set(tenant.get());
        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    static String extractSubdomain(String serverName) {
        if (serverName == null) {
            return "";
        }
        int firstDot = serverName.indexOf('.');
        return firstDot > 0 ? serverName.substring(0, firstDot).toLowerCase(Locale.ROOT) : "";
    }

    private static boolean belongsToAnotherTenant(HttpServletRequest request, TenantInfo tenant) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object sessionTenant = session.getAttribute(SESSION_TENANT);
        return sessionTenant != null && !sessionTenant.equals(tenant.subdomain());
    }

    private static void writeError(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
