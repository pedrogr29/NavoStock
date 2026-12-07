package mx.navostock.cash.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Efectivo que el cajero contó al cerrar su caja (HU-05 CA1).
 */
public record CloseCashSessionRequest(
        @NotNull(message = "Captura el efectivo contado")
        @DecimalMin(value = "0.00", message = "El efectivo contado no puede ser negativo")
        BigDecimal countedCash) {
}
