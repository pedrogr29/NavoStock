package mx.navostock.cash.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashSessionResponse;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Apertura de caja (HU-04). En el MVP cada establecimiento opera con la Caja 1.
 */
@Service
public class CashSessionService {

    static final int DEFAULT_REGISTER = 1;

    private final CashSessionRepository cashSessionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock clock;

    public CashSessionService(CashSessionRepository cashSessionRepository, UserRepository userRepository,
            AuditService auditService, Clock clock) {
        this.cashSessionRepository = cashSessionRepository;
        this.userRepository = userRepository;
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

    private Optional<CashSession> findOpenSession(AuthenticatedUser cashier) {
        return cashSessionRepository.findFirstByCashierIdAndStatus(cashier.id(), CashSessionStatus.OPEN);
    }
}
