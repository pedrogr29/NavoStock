package mx.navostock.cash.dto;

import java.math.BigDecimal;
import java.time.Instant;
import mx.navostock.cash.model.CashSession;

/**
 * Sesión de caja tal como la ve el cajero.
 */
public record CashSessionResponse(
        Long id,
        int registerNumber,
        String cashier,
        BigDecimal initialCash,
        Instant openedAt,
        String status) {

    public static CashSessionResponse from(CashSession session) {
        return new CashSessionResponse(
                session.getId(),
                session.getRegisterNumber(),
                session.getCashier().getFullName(),
                session.getInitialCash(),
                session.getOpenedAt(),
                session.getStatus().name());
    }
}
