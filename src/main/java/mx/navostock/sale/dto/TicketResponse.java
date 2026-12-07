package mx.navostock.sale.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Datos de una venta tal como se imprimen en el ticket (HU-07 CA1).
 */
public record TicketResponse(
        String folio,
        String businessName,
        Instant createdAt,
        String cashier,
        List<TicketLine> items,
        BigDecimal total,
        String paymentMethod,
        BigDecimal amountReceived,
        BigDecimal change,
        int ticketWidthMm,
        boolean reprint) {
}
