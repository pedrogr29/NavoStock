package mx.navostock.inventory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Mercancía recibida de un producto (HU-06). La cantidad debe ser un entero mayor que 0 (CA2).
 */
public record StockEntryRequest(
        @NotNull(message = "El producto es obligatorio")
        Long productId,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor que 0")
        @Max(value = 99999, message = "La cantidad máxima es 99,999")
        Integer quantity,

        @Size(max = 255, message = "La nota admite hasta 255 caracteres")
        String note) {
}
