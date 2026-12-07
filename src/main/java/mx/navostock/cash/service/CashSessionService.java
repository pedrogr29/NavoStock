package mx.navostock.cash.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashCutResponse;
import mx.navostock.cash.dto.CashSessionResponse;
import mx.navostock.cash.dto.PaymentTotal;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.sale.model.PaymentMethod;
import mx.navostock.sale.repository.SaleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Apertura (HU-04), cierre y corte de caja (HU-05). En el MVP cada establecimiento opera con la Caja 1.
 */
@Service
public class CashSessionService {

    static final int DEFAULT_REGISTER = 1;

    private final CashSessionRepository cashSessionRepository;
    private final UserRepository userRepository;
    private final SaleRepository saleRepository;
    private final AuditService auditService;
    private final Clock clock;

    public CashSessionService(CashSessionRepository cashSessionRepository, UserRepository userRepository,
            SaleRepository saleRepository, AuditService auditService, Clock clock) {
        this.cashSessionRepository = cashSessionRepository;
        this.userRepository = userRepository;
        this.saleRepository = saleRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    /**
     * Abre la caja del cajero con su fondo inicial. Un cajero no puede tener dos cajas abiertas.
     */
    @Transactional
    public CashSessionResponse open(AuthenticatedUser cashier, BigDecimal initialCash) {
        Optional<CashSession> current = findOpenSession(cashier);
        if (current.isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "CASH_SESSION_ALREADY_OPEN",
                    "Ya tienes abierta la Caja " + current.get().getRegisterNumber() + ".");
        }
        User user = userRepository.getReferenceById(cashier.id());
        CashSession session = new CashSession(user, DEFAULT_REGISTER, initialCash, clock.instant());
        CashSession saved = cashSessionRepository.save(session);
        auditService.record("CASH_SESSION_OPENED", cashier.username(),
                "Caja " + DEFAULT_REGISTER + " abierta con fondo de $" + initialCash);
        return CashSessionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Optional<CashSessionResponse> findOpen(AuthenticatedUser cashier) {
        return findOpenSession(cashier).map(CashSessionResponse::from);
    }

    /**
     * Cierra la caja abierta del cajero con el efectivo contado y devuelve el corte (HU-05 CA1 y CA2).
     * Una vez cerrada, ya no se pueden registrar ventas en ella (CA3).
     */
    @Transactional
    public CashCutResponse close(AuthenticatedUser cashier, BigDecimal countedCash) {
        CashSession session = findOpenSession(cashier)
                .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, "CASH_SESSION_NOT_OPEN",
                        "No tienes una caja abierta."));
        List<PaymentTotal> totals = totalsOf(session);
        BigDecimal cashSales = totals.stream()
                .filter(total -> total.method().equals(PaymentMethod.CASH.getLabel()))
                .map(PaymentTotal::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        session.close(countedCash, cashSales, clock.instant());
        CashCutResponse cut = CashCutResponse.from(session, totals);
        auditService.record("CASH_SESSION_CLOSED", cashier.username(), "Caja " + session.getRegisterNumber()
                + " cerrada: esperado $" + cut.expectedCash() + ", contado $" + countedCash
                + " (" + cut.result() + ")");
        return cut;
    }

    /**
     * Cortes realizados, del más reciente al más antiguo, para el supervisor (HU-05 CA2).
     */
    @Transactional(readOnly = true)
    public List<CashCutResponse> findCuts() {
        return cashSessionRepository.findTop50ByStatusOrderByClosedAtDesc(CashSessionStatus.CLOSED).stream()
                .map(session -> CashCutResponse.from(session, totalsOf(session)))
                .toList();
    }

    /**
     * Detalle de un corte con los totales vendidos por método de pago (HU-05 CA4).
     */
    @Transactional(readOnly = true)
    public CashCutResponse findCut(Long id) {
        CashSession session = cashSessionRepository.findByIdAndStatus(id, CashSessionStatus.CLOSED)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CASH_CUT_NOT_FOUND",
                        "El corte no existe."));
        return CashCutResponse.from(session, totalsOf(session));
    }

    private List<PaymentTotal> totalsOf(CashSession session) {
        return saleRepository.totalsByPaymentMethod(session.getId()).stream()
                .map(view -> new PaymentTotal(view.getMethod().getLabel(), view.getSales(), view.getTotal()))
                .toList();
    }

    private Optional<CashSession> findOpenSession(AuthenticatedUser cashier) {
        return cashSessionRepository.findFirstByCashierIdAndStatus(cashier.id(), CashSessionStatus.OPEN);
    }
}
