package mx.navostock.cash.repository;

import java.util.Optional;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a las sesiones de caja del establecimiento actual.
 */
public interface CashSessionRepository extends JpaRepository<CashSession, Long> {

    Optional<CashSession> findFirstByCashierIdAndStatus(Long cashierId, CashSessionStatus status);
}
