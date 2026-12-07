package mx.navostock.sale.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.inventory.model.StockMovement;
import mx.navostock.inventory.repository.StockMovementRepository;
import mx.navostock.product.model.Category;
import mx.navostock.product.model.Product;
import mx.navostock.product.model.UnitOfMeasure;
import mx.navostock.product.repository.ProductRepository;
import mx.navostock.sale.dto.SaleItemRequest;
import mx.navostock.sale.dto.SaleRequest;
import mx.navostock.sale.dto.TicketResponse;
import mx.navostock.sale.model.PaymentMethod;
import mx.navostock.sale.model.Sale;
import mx.navostock.sale.repository.SaleRepository;
import mx.navostock.settings.service.StoreSettingsService;
import mx.navostock.tenant.context.TenantContext;
import mx.navostock.tenant.model.TenantInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-24T18:30:00Z");
    private static final AuthenticatedUser LUIS = new AuthenticatedUser(7L, "luis.ramirez", "Luis Ramírez",
            Role.CASHIER);
    private static final Category BEBIDAS = new Category(2L, "Bebidas");

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CashSessionRepository cashSessionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StoreSettingsService storeSettingsService;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private AuditService auditService;

    private final User luisEntity = new User("luis.ramirez", "hash", "Luis Ramírez", Role.CASHIER);
    private final CashSession openSession = new CashSession(luisEntity, 1, new BigDecimal("500.00"), NOW);
    private SaleService service;
    private Product coca;
    private Product sabritas;

    @BeforeEach
    void setUp() {
        TenantContext.set(new TenantInfo(1L, "laesperanza", "Abarrotes La Esperanza", "url", "user", "pass"));
        service = new SaleService(saleRepository, productRepository, cashSessionRepository, userRepository,
                storeSettingsService, stockMovementRepository, auditService, Clock.fixed(NOW, ZoneOffset.UTC));
        coca = product(10L, "Coca-Cola 600 ml", "7501055300075", "18.50");
        sabritas = product(11L, "Sabritas Original 45 g", "7501011115606", "19.00");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private static Product product(Long id, String name, String barcode, String price) {
        Product product = new Product(name, barcode, BEBIDAS, UnitOfMeasure.PIECE, new BigDecimal("10.00"),
                new BigDecimal(price), null);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    private void givenOpenCashAndProducts() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllById(anyCollection())).thenReturn(List.of(coca, sabritas));
    }

    private static SaleRequest request(String received) {
        return new SaleRequest(List.of(new SaleItemRequest(10L, 2), new SaleItemRequest(11L, 1)),
                new BigDecimal(received));
    }

    @Test
    @DisplayName("HU-03 CA2: la venta se guarda con folio, total, cambio y descuenta existencias")
    void registraVentaConFolioYCambio() {
        givenOpenCashAndProducts();
        when(userRepository.getReferenceById(7L)).thenReturn(luisEntity);
        when(storeSettingsService.ticketWidthMm()).thenReturn(80);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            ReflectionTestUtils.setField(sale, "id", 15L);
            return sale;
        });

        TicketResponse ticket = service.register(request("100.00"), LUIS);

        assertThat(ticket.folio()).isEqualTo("V-000015");
        assertThat(ticket.total()).isEqualByComparingTo("56.00");
        assertThat(ticket.change()).isEqualByComparingTo("44.00");
        assertThat(ticket.items()).hasSize(2);
        assertThat(ticket.businessName()).isEqualTo("Abarrotes La Esperanza");
        assertThat(coca.getStock()).isEqualTo(-2);
        assertThat(sabritas.getStock()).isEqualTo(-1);
        verify(auditService).record(eq("SALE_REGISTERED"), eq("luis.ramirez"), anyString());
        verify(stockMovementRepository, times(2)).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("HU-03 CA4: sin caja abierta no se puede cobrar")
    void sinCajaAbiertaNoSePuedeCobrar() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(request("100.00"), LUIS))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("CASH_SESSION_NOT_OPEN");
        verify(saleRepository, never()).save(any(Sale.class));
    }

    @Test
    @DisplayName("HU-03 CA2: un pago menor al total se rechaza y no descuenta existencias")
    void pagoMenorAlTotalSeRechaza() {
        givenOpenCashAndProducts();
        when(userRepository.getReferenceById(7L)).thenReturn(luisEntity);

        assertThatThrownBy(() -> service.register(request("50.00"), LUIS))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("INSUFFICIENT_PAYMENT");
        assertThat(coca.getStock()).isZero();
        verify(saleRepository, never()).save(any(Sale.class));
    }

    @Test
    void productoInexistenteOInactivoSeRechaza() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllById(anyCollection())).thenReturn(List.of(coca));

        assertThatThrownBy(() -> service.register(request("100.00"), LUIS))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRODUCT_NOT_AVAILABLE");
    }

    private Sale savedSale() {
        Sale sale = new Sale(openSession, luisEntity, PaymentMethod.CASH, NOW);
        sale.addItem(coca, 1);
        sale.registerPayment(new BigDecimal("20.00"));
        ReflectionTestUtils.setField(sale, "id", 3L);
        sale.assignFolio();
        return sale;
    }

    @Test
    @DisplayName("HU-07 CA1: el ticket trae negocio, folio, fecha, productos, total, pago y cambio")
    void consultaElTicketPorFolio() {
        when(saleRepository.findByFolio("V-000003")).thenReturn(Optional.of(savedSale()));
        when(storeSettingsService.ticketWidthMm()).thenReturn(58);

        TicketResponse ticket = service.findTicket(" v-000003 ");

        assertThat(ticket.folio()).isEqualTo("V-000003");
        assertThat(ticket.createdAt()).isEqualTo(NOW);
        assertThat(ticket.cashier()).isEqualTo("Luis Ramírez");
        assertThat(ticket.paymentMethod()).isEqualTo("Efectivo");
        assertThat(ticket.amountReceived()).isEqualByComparingTo("20.00");
        assertThat(ticket.change()).isEqualByComparingTo("1.50");
        assertThat(ticket.ticketWidthMm()).isEqualTo(58);
        assertThat(ticket.reprint()).isFalse();
    }

    @Test
    @DisplayName("HU-07 CA3: la reimpresión se marca y queda en la bitácora")
    void reimpresionSeMarcaYSeRegistra() {
        when(saleRepository.findByFolio("V-000003")).thenReturn(Optional.of(savedSale()));
        when(storeSettingsService.ticketWidthMm()).thenReturn(80);

        TicketResponse ticket = service.reprint("V-000003", "luis.ramirez");

        assertThat(ticket.reprint()).isTrue();
        verify(auditService).record(eq("TICKET_REPRINTED"), eq("luis.ramirez"), anyString());
    }

    @Test
    void folioInexistenteSeRechaza() {
        when(saleRepository.findByFolio("V-999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findTicket("V-999999"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("No existe una venta con el folio V-999999.");
    }
}
