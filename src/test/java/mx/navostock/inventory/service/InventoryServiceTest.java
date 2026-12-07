package mx.navostock.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
import mx.navostock.common.exception.BusinessException;
import mx.navostock.inventory.dto.StockEntryRequest;
import mx.navostock.inventory.dto.StockMovementResponse;
import mx.navostock.inventory.model.MovementType;
import mx.navostock.inventory.model.StockMovement;
import mx.navostock.inventory.repository.StockMovementRepository;
import mx.navostock.product.model.Category;
import mx.navostock.product.model.Product;
import mx.navostock.product.model.UnitOfMeasure;
import mx.navostock.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T17:00:00Z");
    private static final AuthenticatedUser ANA = new AuthenticatedUser(3L, "ana.soto", "Ana Soto", Role.SUPERVISOR);

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    private InventoryService service;
    private Product leche;
    private final User anaEntity = new User("ana.soto", "hash", "Ana Soto", Role.SUPERVISOR);

    @BeforeEach
    void setUp() {
        service = new InventoryService(productRepository, stockMovementRepository, userRepository, auditService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        leche = new Product("Leche Lala 1 L", "7501020515343", new Category(4L, "Lácteos"), UnitOfMeasure.PIECE,
                new BigDecimal("24.00"), new BigDecimal("29.00"), 12);
        leche.increaseStock(5);
    }

    @Test
    @DisplayName("HU-06 CA1: una entrada de 10 sobre 5 deja la existencia en 15 y guarda el movimiento")
    void entradaSumaExistencias() {
        when(productRepository.findById(8L)).thenReturn(Optional.of(leche));
        when(userRepository.getReferenceById(3L)).thenReturn(anaEntity);
        when(stockMovementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovementResponse movement = service.registerEntry(new StockEntryRequest(8L, 10, " Factura 1520 "), ANA);

        assertThat(leche.getStock()).isEqualTo(15);
        assertThat(movement.type()).isEqualTo("Entrada");
        assertThat(movement.quantity()).isEqualTo(10);
        assertThat(movement.stockAfter()).isEqualTo(15);
        assertThat(movement.user()).isEqualTo("Ana Soto");
        assertThat(movement.note()).isEqualTo("Factura 1520");
        assertThat(movement.createdAt()).isEqualTo(NOW);
        verify(auditService).record(eq("STOCK_ENTRY"), eq("ana.soto"), anyString());
    }

    @Test
    void productoDesactivadoNoRecibeEntradas() {
        leche.setActive(false);
        when(productRepository.findById(8L)).thenReturn(Optional.of(leche));

        assertThatThrownBy(() -> service.registerEntry(new StockEntryRequest(8L, 10, null), ANA))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRODUCT_NOT_AVAILABLE");
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("HU-06 CA3: el historial del producto muestra el movimiento de tipo «Entrada»")
    void historialMuestraLaEntrada() {
        leche.increaseStock(10);
        StockMovement entry = new StockMovement(leche, MovementType.ENTRY, 10, anaEntity, null, NOW);
        when(productRepository.existsById(8L)).thenReturn(true);
        when(stockMovementRepository.findTop50ByProductIdOrderByCreatedAtDescIdDesc(8L)).thenReturn(List.of(entry));

        assertThat(service.history(8L)).singleElement().satisfies(item -> {
            assertThat(item.type()).isEqualTo("Entrada");
            assertThat(item.stockAfter()).isEqualTo(15);
        });
    }

    @Test
    void historialDeProductoInexistente() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.history(99L))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRODUCT_NOT_FOUND");
    }
}
