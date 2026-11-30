package mx.navostock.cash.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Fondo inicial de efectivo capturado al abrir la caja.
 */
public record OpenCashSessionRequest(
        @NotNull(message = "El fondo inicial es obligatorio")
        @DecimalMin(value = "0.00", message = "El fondo inicial no puede ser negativo")
        BigDecimal initialCash) {
}
