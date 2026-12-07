package mx.navostock.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Pruebas de integración con dos establecimientos reales en MySQL (Retrospectiva 1, AC-1).
 * Se ejecutan en GitHub Actions, que levanta MySQL y define NAVO_IT_MYSQL_URL.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "NAVO_IT_MYSQL_URL", matches = ".+")
class TenantIsolationIntegrationTest {

    static final String PASSWORD = "Prueba2026!";
    private static final String DB_PARAMS = "?useSSL=false&allowPublicKeyRetrieval=true";

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void databases(DynamicPropertyRegistry registry) throws SQLException {
        String base = System.getenv("NAVO_IT_MYSQL_URL");
        String user = System.getenv("NAVO_IT_MYSQL_USER");
        String password = System.getenv("NAVO_IT_MYSQL_PASSWORD");
        prepareDatabases(base, user, password);
        registry.add("navostock.central.url", () -> base + "/navo_it_central" + DB_PARAMS);
        registry.add("navostock.central.username", () -> user);
        registry.add("navostock.central.password", () -> password);
        registry.add("navostock.initial-password", () -> PASSWORD);
    }

    private static void prepareDatabases(String base, String user, String password) throws SQLException {
        try (Connection connection = DriverManager.getConnection(base + "/" + DB_PARAMS, user, password);
                Statement statement = connection.createStatement()) {
            for (String db : new String[] {"navo_it_central", "navo_it_a", "navo_it_b"}) {
                statement.execute("DROP DATABASE IF EXISTS " + db);
                statement.execute("CREATE DATABASE " + db);
            }
        }
        String centralUrl = base + "/navo_it_central" + DB_PARAMS;
        Flyway.configure().dataSource(centralUrl, user, password).locations("classpath:db/central").load().migrate();
        String insert = "INSERT INTO tenants (subdomain, business_name, db_url, db_username, db_password) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(centralUrl, user, password);
                PreparedStatement statement = connection.prepareStatement(insert)) {
            addTenant(statement, "tienda-a", "Tienda A", base + "/navo_it_a" + DB_PARAMS, user, password);
            addTenant(statement, "tienda-b", "Tienda B", base + "/navo_it_b" + DB_PARAMS, user, password);
        }
    }

    private static void addTenant(PreparedStatement statement, String subdomain, String name, String url,
            String user, String password) throws SQLException {
        statement.setString(1, subdomain);
        statement.setString(2, name);
        statement.setString(3, url);
        statement.setString(4, user);
        statement.setString(5, password);
        statement.executeUpdate();
    }

    static RequestPostProcessor host(String tenant) {
        return request -> {
            request.setServerName(tenant + ".localhost");
            return request;
        };
    }

    MockHttpSession login(String tenant, String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}";
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login").with(host(tenant)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    Integer createProduct(String tenant, MockHttpSession admin, String barcode) throws Exception {
        String body = "{\"name\":\"Producto " + barcode + "\",\"barcode\":\"" + barcode + "\",\"categoryId\":1,"
                + "\"unitOfMeasure\":\"PIECE\",\"purchasePrice\":8,\"salePrice\":12.5,\"confirmBelowCost\":false}";
        String response = mvc.perform(post("/api/v1/products").with(host(tenant)).with(csrf()).session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    void ensureCashOpen(String tenant, MockHttpSession cashier) throws Exception {
        int code = mvc.perform(post("/api/v1/cash-sessions").with(host(tenant)).with(csrf()).session(cashier)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"initialCash\":500}"))
                .andReturn().getResponse().getStatus();
        if (code != 201 && code != 409) {
            throw new IllegalStateException("No se pudo abrir la caja: " + code);
        }
    }

    String registerSale(String tenant, MockHttpSession cashier, Integer productId) throws Exception {
        String body = "{\"items\":[{\"productId\":" + productId + ",\"quantity\":2}],\"amountReceived\":50}";
        String response = mvc.perform(post("/api/v1/sales").with(host(tenant)).with(csrf()).session(cashier)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.change").value(25.0))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.folio");
    }

    @Test
    @DisplayName("HU-01 CA4: los productos de un establecimiento no aparecen en otro")
    void productosNoSeVenEnOtroEstablecimiento() throws Exception {
        MockHttpSession adminA = login("tienda-a", "admin");
        MockHttpSession adminB = login("tienda-b", "admin");
        createProduct("tienda-a", adminA, "7500000000011");

        mvc.perform(get("/api/v1/products").with(host("tienda-a")).session(adminA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].barcode", hasItem("7500000000011")));
        mvc.perform(get("/api/v1/products").with(host("tienda-b")).session(adminB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].barcode", not(hasItem("7500000000011"))));
    }

    @Test
    @DisplayName("HU-01 CA4: la sesión de un establecimiento no sirve en otro")
    void sesionDeUnEstablecimientoNoSirveEnOtro() throws Exception {
        MockHttpSession adminA = login("tienda-a", "admin");

        mvc.perform(get("/api/v1/products").with(host("tienda-b")).session(adminA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    @DisplayName("HU-01 CA4: una venta de un establecimiento no se consulta desde otro")
    void ventaNoSeConsultaDesdeOtroEstablecimiento() throws Exception {
        MockHttpSession adminA = login("tienda-a", "admin");
        MockHttpSession cashierA = login("tienda-a", "cajero");
        MockHttpSession cashierB = login("tienda-b", "cajero");
        Integer productId = createProduct("tienda-a", adminA, "7500000000028");
        ensureCashOpen("tienda-a", cashierA);
        String folio = registerSale("tienda-a", cashierA, productId);

        mvc.perform(get("/api/v1/sales/" + folio).with(host("tienda-a")).session(cashierA))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/sales/" + folio).with(host("tienda-b")).session(cashierB))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DoD: el cajero recibe «acceso denegado» al intentar registrar un producto")
    void cajeroNoPuedeRegistrarProductos() throws Exception {
        MockHttpSession cashierA = login("tienda-a", "cajero");
        String body = "{\"name\":\"X\",\"barcode\":\"7500000000035\",\"categoryId\":1,\"unitOfMeasure\":\"PIECE\","
                + "\"purchasePrice\":1,\"salePrice\":2,\"confirmBelowCost\":false}";

        mvc.perform(post("/api/v1/products").with(host("tienda-a")).with(csrf()).session(cashierA)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void subdominioNoRegistradoResponde404() throws Exception {
        mvc.perform(get("/api/v1/tenant/info").with(host("no-existe")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    @Test
    @DisplayName("HU-03 CA4: sin caja abierta el servidor rechaza la venta")
    void sinCajaAbiertaNoSeCobra() throws Exception {
        MockHttpSession adminB = login("tienda-b", "admin");
        Integer productId = createProduct("tienda-b", adminB, "7500000000042");
        String body = "{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}],\"amountReceived\":50}";

        mvc.perform(post("/api/v1/sales").with(host("tienda-b")).with(csrf()).session(adminB)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CASH_SESSION_NOT_OPEN"));
    }

    @Test
    @DisplayName("Rendimiento: tiempos de respuesta del escaneo y del cobro")
    void tiemposDeRespuesta() throws Exception {
        MockHttpSession adminA = login("tienda-a", "admin");
        MockHttpSession cashierA = login("tienda-a", "cajero");
        Integer productId = createProduct("tienda-a", adminA, "7500000000059");
        ensureCashOpen("tienda-a", cashierA);
        List<Long> scans = new ArrayList<>();
        List<Long> sales = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            long start = System.nanoTime();
            mvc.perform(get("/api/v1/products/barcode/7500000000059").with(host("tienda-a")).session(cashierA))
                    .andExpect(status().isOk());
            scans.add((System.nanoTime() - start) / 1_000_000);
        }
        for (int i = 0; i < 30; i++) {
            long start = System.nanoTime();
            registerSale("tienda-a", cashierA, productId);
            sales.add((System.nanoTime() - start) / 1_000_000);
        }
        writeReport(scans, sales);
        assertThat(percentile(scans, 95)).isLessThan(1000);
        assertThat(percentile(sales, 95)).isLessThan(1000);
    }

    private static long percentile(List<Long> values, int percent) {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int index = (int) Math.ceil(percent / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(index, 0));
    }

    private static String row(String name, List<Long> values) {
        double average = values.stream().mapToLong(Long::longValue).average().orElse(0);
        return String.format(Locale.ROOT, "| %s | %d | %.1f | %d | %d |%n", name, values.size(), average,
                percentile(values, 95), Collections.max(values));
    }

    private static void writeReport(List<Long> scans, List<Long> sales) throws Exception {
        String report = "## Rendimiento (MySQL 8, GitHub Actions)\n\n"
                + "| Operación | Solicitudes | Promedio (ms) | Percentil 95 (ms) | Máximo (ms) |\n"
                + "|---|---|---|---|---|\n"
                + row("Escanear producto por código de barras", scans)
                + row("Registrar venta (cobro)", sales);
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "rendimiento.md"), report, StandardCharsets.UTF_8);
    }
}
