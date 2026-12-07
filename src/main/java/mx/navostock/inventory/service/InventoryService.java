package mx.navostock.inventory.service;

import java.time.Clock;
import java.util.List;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.inventory.dto.StockEntryRequest;
import mx.navostock.inventory.dto.StockMovementResponse;
import mx.navostock.inventory.model.MovementType;
import mx.navostock.inventory.model.StockMovement;
import mx.navostock.inventory.repository.StockMovementRepository;
import mx.navostock.product.model.Product;
import mx.navostock.product.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entradas de mercancía e historial de existencias (HU-06).
 */
@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public InventoryService(ProductRepository productRepository, StockMovementRepository stockMovementRepository,
            UserRepository userRepository, AuditService auditService, Clock clock) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    /**
     * Suma la mercancía recibida a la existencia y guarda el movimiento con fecha, usuario y cantidad (CA1).
     */
    @Transactional
    public StockMovementResponse registerEntry(StockEntryRequest request, AuthenticatedUser user) {
        Product product = productRepository.findById(request.productId())
                .filter(Product::isActive)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "PRODUCT_NOT_AVAILABLE",
                        "El producto no existe o está desactivado."));
        product.increaseStock(request.quantity());
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        StockMovement movement = stockMovementRepository.save(new StockMovement(product, MovementType.ENTRY,
                request.quantity(), userRepository.getReferenceById(user.id()), note, clock.instant()));
        auditService.record("STOCK_ENTRY", user.username(), "Entrada de " + request.quantity() + " unidades de "
                + product.getName() + "; existencia " + product.getStock());
        return StockMovementResponse.from(movement);
    }

    /**
     * Devuelve los últimos 50 movimientos del producto, del más reciente al más antiguo (CA3).
     */
    @Transactional(readOnly = true)
    public List<StockMovementResponse> history(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Producto no encontrado.");
        }
        return stockMovementRepository.findTop50ByProductIdOrderByCreatedAtDescIdDesc(productId).stream()
                .map(StockMovementResponse::from)
                .toList();
    }
}
