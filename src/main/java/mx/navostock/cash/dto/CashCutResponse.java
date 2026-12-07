package mx.navostock.cash.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import mx.navostock.cash.model.CashSession;

/**
 * Corte de caja: efectivo esperado contra contado y totales por método de pago (HU-05).
 */
public record CashCutResponse(
        Long id,
        int registerNumber,
        String cashier,
        Instant openedAt,
        Instant closedAt,
        BigDecimal initialCash,
        BigDecimal cashSales,
        BigDecimal expectedCash,
        BigDecimal countedCash,
        BigDecimal difference,
        String result,
        List<PaymentTotal> totalsByMethod) {

    public static final String BALANCED = "Cuadrada";
    public static final String WITH_DIFFERENCE = "Con diferencia";

    public static CashCutResponse from(CashSession session, List<PaymentTotal> totals) {
        return new CashCutResponse(
                session.getId(),
                session.getRegisterNumber(),
                session.getCashier().getFullName(),
                session.getOpenedAt(),
                session.getClosedAt(),
                session.getInitialCash(),
                session.getCashSales(),
                session.getExpectedCash(),
                session.getCountedCash(),
                session.getDifferenceAmount(),
                session.hasDifference() ? WITH_DIFFERENCE : BALANCED,
                totals);
    }
}
