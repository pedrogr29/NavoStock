package mx.navostock.product.service;

import java.util.List;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.product.dto.CategoryResponse;
import mx.navostock.product.dto.ProductRequest;
import mx.navostock.product.dto.ProductResponse;
import mx.navostock.product.model.Category;
import mx.navostock.product.model.Product;
import mx.navostock.product.repository.CategoryRepository;
import mx.navostock.product.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas para registrar y consultar productos (HU-02).
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final AuditService auditService;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
            AuditService auditService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.auditService = auditService;
    }

    /**
     * Registra un producto activo con existencia 0. Rechaza códigos de barras repetidos y pide confirmación
     * cuando el precio de venta es menor que el de compra.
     */
    @Transactional
    public ProductResponse create(ProductRequest request, String username) {
        String barcode = request.barcode().trim();
        if (productRepository.existsByBarcode(barcode)) {
            throw new BusinessException(HttpStatus.CONFLICT, "BARCODE_DUPLICATED",
                    "El código de barras ya está registrado.");
        }
        if (isBelowCost(request) && !request.confirmBelowCost()) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "PRICE_BELOW_COST",
                    "El precio de venta es menor que el precio de compra. Confirma para registrarlo.");
        }
        Category category = findCategory(request.categoryId());
        Product product = new Product(request.name().trim(), barcode, category, request.unitOfMeasure(),
                request.purchasePrice(), request.salePrice(), request.minStock());
        Product saved = productRepository.save(product);
        auditService.record("PRODUCT_CREATED", username, "Producto " + saved.getName() + " (" + barcode + ")");
        return ProductResponse.from(saved);
    }

    /**
     * Modifica un producto (HU-12 CA1). Valida el código de barras contra los demás productos y pide confirmación
     * si el precio de venta queda menor que el de compra.
     */
    @Transactional
    public ProductResponse update(Long id, ProductRequest request, String username) {
        Product product = findProduct(id);
        String barcode = request.barcode().trim();
        if (productRepository.existsByBarcodeAndIdNot(barcode, id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "BARCODE_DUPLICATED",
                    "El código de barras ya está registrado.");
        }
        if (isBelowCost(request) && !request.confirmBelowCost()) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "PRICE_BELOW_COST",
                    "El precio de venta es menor que el precio de compra. Confirma para registrarlo.");
        }
        Category category = findCategory(request.categoryId());
        product.update(request.name().trim(), barcode, category, request.unitOfMeasure(), request.purchasePrice(),
                request.salePrice(), request.minStock());
        auditService.record("PRODUCT_UPDATED", username, "Producto " + product.getName() + " ("
                + barcode + "), precio de venta $" + request.salePrice());
        return ProductResponse.from(product);
    }

    /**
     * Activa o desactiva un producto (HU-12 CA2 y CA3). Desactivado deja de venderse, pero no se borra.
     */
    @Transactional
    public ProductResponse changeStatus(Long id, boolean active, String username) {
        Product product = findProduct(id);
        product.setActive(active);
        auditService.record(active ? "PRODUCT_ACTIVATED" : "PRODUCT_DEACTIVATED", username,
                "Producto " + product.getName() + " (" + product.getBarcode() + ")");
        return ProductResponse.from(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAllByOrderByNameAsc().stream().map(ProductResponse::from).toList();
    }

    /**
     * Busca un producto activo por su código de barras para agregarlo al carrito (HU-03 CA1 y CA3).
     */
    @Transactional(readOnly = true)
    public ProductResponse findForSale(String barcode) {
        return productRepository.findByBarcodeAndActiveTrue(barcode.trim())
                .map(ProductResponse::from)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "Producto no encontrado."));
    }

    /**
     * Busca hasta 10 productos activos cuyo nombre contenga el texto (HU-03 CA1).
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return productRepository.findTop10ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(text.trim())
                .stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "Producto no encontrado."));
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND",
                        "La categoría seleccionada no existe."));
    }

    private static boolean isBelowCost(ProductRequest request) {
        return request.salePrice().compareTo(request.purchasePrice()) < 0;
    }
}
