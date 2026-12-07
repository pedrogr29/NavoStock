package mx.navostock.sale.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.inventory.model.MovementType;
import mx.navostock.inventory.model.StockMovement;
import mx.navostock.inventory.repository.StockMovementRepository;
import mx.navostock.product.model.Product;
import mx.navostock.product.repository.ProductRepository;
import mx.navostock.sale.dto.SaleItemRequest;
import mx.navostock.sale.dto.SaleRequest;
import mx.navostock.sale.dto.TicketLine;
import mx.navostock.sale.dto.TicketResponse;
import mx.navostock.sale.model.PaymentMethod;
import mx.navostock.sale.model.Sale;
import mx.navostock.sale.repository.SaleRepository;
import mx.navostock.settings.service.StoreSettingsService;
import mx.navostock.tenant.context.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registro de ventas en efectivo (HU-03) y consulta de sus tickets (HU-07).
 */
@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final CashSessionRepository cashSessionRepository;
    private final UserRepository userRepository;
    private final StoreSettingsService storeSettingsService;
    private final StockMovementRepository stockMovementRepository;
    private final AuditService auditService;
    private final Clock clock;

    public SaleService(SaleRepository saleRepository, ProductRepository productRepository,
            CashSessionRepository cashSessionRepository, UserRepository userRepository,
            StoreSettingsService storeSettingsService, StockMovementRepository stockMovementRepository,
            AuditService auditService, Clock clock) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.cashSessionRepository = cashSessionRepository;
        this.userRepository = userRepository;
        this.storeSettingsService = storeSettingsService;
        this.stockMovementRepository = stockMovementRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    /**
     * Cobra la venta: exige caja abierta (CA4), toma los precios del catálogo, valida que el efectivo alcance,
     * descuenta existencias y asigna un folio único (CA2).
     */
    @Transactional
    public TicketResponse register(SaleRequest request, AuthenticatedUser cashier) {
        CashSession cashSession = cashSessionRepository
                .findFirstByCashierIdAndStatus(cashier.id(), CashSessionStatus.OPEN)
                .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, "CASH_SESSION_NOT_OPEN",
                        "No tienes una caja abierta. Abre tu caja para poder cobrar."));
        Map<Long, Product> products = loadProducts(request.items());
        User user = userRepository.getReferenceById(cashier.id());
        Sale sale = new Sale(cashSession, user, PaymentMethod.CASH, clock.instant());
        request.items().forEach(item -> sale.addItem(products.get(item.productId()), item.quantity()));
        if (request.amountReceived().compareTo(sale.getTotal()) < 0) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_PAYMENT",
                    "El efectivo recibido es menor que el total de la venta.");
        }
        sale.registerPayment(request.amountReceived());
        Sale saved = saleRepository.save(sale);
        saved.assignFolio();
        request.items().forEach(item -> {
            Product product = products.get(item.productId());
            product.decreaseStock(item.quantity());
            stockMovementRepository.save(new StockMovement(product, MovementType.SALE, -item.quantity(), user,
                    "Venta " + saved.getFolio(), saved.getCreatedAt()));
        });
        auditService.record("SALE_REGISTERED", cashier.username(),
                "Venta " + saved.getFolio() + " por $" + saved.getTotal());
        return toTicket(saved, cashier.fullName(), false);
    }

    /**
     * Devuelve el ticket de una venta por su folio (HU-07 CA1).
     */
    @Transactional(readOnly = true)
    public TicketResponse findTicket(String folio) {
        Sale sale = findByFolio(folio);
        return toTicket(sale, sale.getCashier().getFullName(), false);
    }

    /**
     * Devuelve el ticket marcado como reimpresión y lo registra en la bitácora (HU-07 CA3).
     */
    @Transactional
    public TicketResponse reprint(String folio, String username) {
        Sale sale = findByFolio(folio);
        auditService.record("TICKET_REPRINTED", username, "Reimpresión del ticket " + sale.getFolio());
        return toTicket(sale, sale.getCashier().getFullName(), true);
    }

    private Sale findByFolio(String folio) {
        String normalized = folio.trim().toUpperCase(Locale.ROOT);
        return saleRepository.findByFolio(normalized)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SALE_NOT_FOUND",
                        "No existe una venta con el folio " + normalized + "."));
    }

    private Map<Long, Product> loadProducts(List<SaleItemRequest> items) {
        Set<Long> ids = items.stream().map(SaleItemRequest::productId).collect(Collectors.toSet());
        Map<Long, Product> products = productRepository.findAllById(ids).stream()
                .filter(Product::isActive)
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        if (products.size() != ids.size()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PRODUCT_NOT_AVAILABLE",
                    "Un producto del carrito ya no está disponible. Quítalo y vuelve a intentarlo.");
        }
        return products;
    }

    private TicketResponse toTicket(Sale sale, String cashierName, boolean reprint) {
        List<TicketLine> lines = sale.getItems().stream().map(TicketLine::from).toList();
        return new TicketResponse(sale.getFolio(), TenantContext.require().businessName(), sale.getCreatedAt(),
                cashierName, lines, sale.getTotal(), sale.getPaymentMethod().getLabel(), sale.getAmountReceived(),
                sale.getChangeAmount(), storeSettingsService.ticketWidthMm(), reprint);
    }
}
