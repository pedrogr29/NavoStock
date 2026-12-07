package mx.navostock.sale.dto;

import java.math.BigDecimal;
import mx.navostock.sale.model.SaleItem;

/**
 * Renglón del ticket.
 */
public record TicketLine(String product, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {

    public static TicketLine from(SaleItem item) {
        return new TicketLine(item.getProductName(), item.getQuantity(), item.getUnitPrice(), item.getSubtotal());
    }
}
