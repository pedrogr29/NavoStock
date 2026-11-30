package mx.navostock.tenant.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TenantFilterTest {

    @Test
    @DisplayName("HU-01 CA4: el establecimiento se toma del subdominio")
    void extraeElSubdominioDelHost() {
        assertThat(TenantFilter.extractSubdomain("LaEsperanza.navostock.com")).isEqualTo("laesperanza");
        assertThat(TenantFilter.extractSubdomain("laesperanza.localhost")).isEqualTo("laesperanza");
    }

    @Test
    void sinSubdominioDevuelveVacio() {
        assertThat(TenantFilter.extractSubdomain("localhost")).isEmpty();
        assertThat(TenantFilter.extractSubdomain(null)).isEmpty();
    }
}
