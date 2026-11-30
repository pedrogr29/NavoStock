package mx.navostock.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.product.dto.CategoryResponse;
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
class ProductServiceTest {

    private static final Category BEBIDAS = new Category(2L, "Bebidas");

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

    private static ProductRequest request(String purchase, String sale, boolean confirm) {
        return new ProductRequest("Coca-Cola 600 ml", " 7501055300075 ", 2L, UnitOfMeasure.PIECE,
                new BigDecimal(purchase), new BigDecimal(sale), 12, confirm);
    }

    @Test
    @DisplayName("HU-02 CA1: el producto se registra activo y con existencia 0")
    void registraProductoActivoConExistenciaCero() {
        when(productRepository.existsByBarcode("7501055300075")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(BEBIDAS));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result = service.create(request("16.50", "20.00", false), "maria.lopez");

        assertThat(result.barcode()).isEqualTo("7501055300075");
        assertThat(result.category()).isEqualTo("Bebidas");
        assertThat(result.stock()).isZero();
        assertThat(result.active()).isTrue();
        verify(auditService).record(eq("PRODUCT_CREATED"), eq("maria.lopez"), anyString());
    }

    @Test
    @DisplayName("HU-02 CA2: un código de barras repetido se rechaza")
    void rechazaCodigoDeBarrasRepetido() {
        when(productRepository.existsByBarcode("7501055300075")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("16.50", "20.00", false), "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El código de barras ya está registrado.");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("HU-02 CA4: precio de venta menor al de compra pide confirmación")
    void precioMenorAlCostoPideConfirmacion() {
        when(productRepository.existsByBarcode("7501055300075")).thenReturn(false);

        assertThatThrownBy(() -> service.create(request("20.00", "19.00", false), "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("PRICE_BELOW_COST");
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("HU-02 CA4: con confirmación, el producto se registra aunque el precio sea menor")
    void precioMenorAlCostoConfirmadoSeRegistra() {
        when(productRepository.existsByBarcode("7501055300075")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(BEBIDAS));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result = service.create(request("20.00", "19.00", true), "maria.lopez");

        assertThat(result.salePrice()).isEqualByComparingTo("19.00");
    }

    @Test
    void categoriaInexistenteSeRechaza() {
        when(productRepository.existsByBarcode("7501055300075")).thenReturn(false);
        when(categoryRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request("16.50", "20.00", false), "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("CATEGORY_NOT_FOUND");
    }

    @Test
    void listaProductosYCategorias() {
        Product product = new Product("Leche Lala 1 L", "7501020515343", new Category(4L, "Lácteos"),
                UnitOfMeasure.PIECE, new BigDecimal("24.00"), new BigDecimal("29.00"), 12);
        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(product));
        when(categoryRepository.findAllByOrderByNameAsc()).thenReturn(List.of(BEBIDAS));

        List<ProductResponse> products = service.findAll();
        List<CategoryResponse> categories = service.findCategories();

        assertThat(products).singleElement().satisfies(item -> assertThat(item.lowStock()).isTrue());
        assertThat(categories).extracting(CategoryResponse::name).containsExactly("Bebidas");
    }
}
