package mx.navostock.cash.dto;

import java.math.BigDecimal;

/**
 * Ventas y total de una caja con un método de pago (HU-05 CA4).
 */
public record PaymentTotal(String method, long sales, BigDecimal total) {
}
