package mx.navostock.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.product.model.Category;
import mx.navostock.product.model.Product;
import mx.navostock.product.model.UnitOfMeasure;
import mx.navostock.product.repository.CategoryRepository;
import mx.navostock.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductSaleLookupTest {

    private static final Product COCA = new Product("Coca-Cola 600 ml", "7501055300075",
            new Category(2L, "Bebidas"), UnitOfMeasure.PIECE, new BigDecimal("14.00"), new BigDecimal("18.50"), null);

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private AuditService auditService;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepository, categoryRepository, auditService);
    }

    @Test
    @DisplayName("HU-03 CA1: el código escaneado devuelve el producto con su precio de venta")
    void encuentraProductoPorCodigoDeBarras() {
        when(productRepository.findByBarcodeAndActiveTrue("7501055300075")).thenReturn(Optional.of(COCA));

        assertThat(service.findForSale(" 7501055300075 ").salePrice()).isEqualByComparingTo("18.50");
    }

    @Test
    @DisplayName("HU-03 CA3: un código no registrado responde «Producto no encontrado»")
    void codigoNoRegistradoNoSeEncuentra() {
        when(productRepository.findByBarcodeAndActiveTrue("0000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findForSale("0000"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Producto no encontrado.");
    }

    @Test
    @DisplayName("HU-03 CA1: la búsqueda por nombre devuelve productos activos")
    void buscaPorNombre() {
        when(productRepository.findTop10ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc("coca"))
                .thenReturn(List.of(COCA));

        assertThat(service.search(" coca ")).hasSize(1);
    }

    @Test
    void busquedaVaciaNoConsultaLaBase() {
        assertThat(service.search("  ")).isEmpty();
        verifyNoInteractions(productRepository);
    }
}
