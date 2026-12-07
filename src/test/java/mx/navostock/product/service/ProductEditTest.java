package mx.navostock.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.product.dto.ProductRequest;
import mx.navostock.product.dto.ProductResponse;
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
class ProductEditTest {

    private static final Category BEBIDAS = new Category(2L, "Bebidas");

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private AuditService auditService;

    private ProductService service;
    private Product coca;

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepository, categoryRepository, auditService);
        coca = new Product("Coca-Cola 600 ml", "7501055300075", BEBIDAS, UnitOfMeasure.PIECE,
                new BigDecimal("14.00"), new BigDecimal("18.50"), null);
    }

    private static ProductRequest request(String sale, boolean confirm) {
        return new ProductRequest("Coca-Cola 600 ml", "7501055300075", 2L, UnitOfMeasure.PIECE,
                new BigDecimal("14.00"), new BigDecimal(sale), 6, confirm);
    }

    @Test
    @DisplayName("HU-12 CA1: el administrador cambia el precio de venta")
    void cambiaElPrecioDeVenta() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(coca));
        when(productRepository.existsByBarcodeAndIdNot("7501055300075", 10L)).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(BEBIDAS));

        ProductResponse result = service.update(10L, request("20.00", false), "maria.lopez");

        assertThat(result.salePrice()).isEqualByComparingTo("20.00");
        assertThat(result.minStock()).isEqualTo(6);
        verify(auditService).record(eq("PRODUCT_UPDATED"), eq("maria.lopez"), anyString());
    }

    @Test
    void codigoDeOtroProductoSeRechaza() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(coca));
        when(productRepository.existsByBarcodeAndIdNot("7501055300075", 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(10L, request("20.00", false), "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("BARCODE_DUPLICATED");
    }

    @Test
    void precioMenorAlCostoPideConfirmacionAlEditar() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(coca));
        when(productRepository.existsByBarcodeAndIdNot("7501055300075", 10L)).thenReturn(false);

        assertThatThrownBy(() -> service.update(10L, request("10.00", false), "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRICE_BELOW_COST");
    }

    @Test
    @DisplayName("HU-12 CA2 y CA3: el producto se desactiva y se vuelve a activar")
    void desactivaYReactiva() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(coca));

        assertThat(service.changeStatus(10L, false, "maria.lopez").active()).isFalse();
        assertThat(service.changeStatus(10L, true, "maria.lopez").active()).isTrue();
        verify(auditService).record(eq("PRODUCT_DEACTIVATED"), eq("maria.lopez"), anyString());
        verify(auditService).record(eq("PRODUCT_ACTIVATED"), eq("maria.lopez"), anyString());
    }

    @Test
    void productoInexistenteNoSeEdita() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(99L, false, "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRODUCT_NOT_FOUND");
    }
}
