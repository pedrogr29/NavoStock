package mx.navostock.sale.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * Venta a cobrar: productos del carrito y efectivo recibido. Los precios los pone el servidor.
 */
public record SaleRequest(
        @NotEmpty(message = "Agrega al menos un producto al carrito")
        List<@Valid @NotNull SaleItemRequest> items,

        @NotNull(message = "Captura el efectivo recibido")
        @DecimalMin(value = "0.00", message = "El efectivo recibido no puede ser negativo")
        BigDecimal amountReceived) {
}
