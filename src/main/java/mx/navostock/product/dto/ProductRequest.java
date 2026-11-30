package mx.navostock.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import mx.navostock.product.model.UnitOfMeasure;

/**
 * Datos para registrar un producto. {@code confirmBelowCost} confirma un precio de venta menor al de compra.
 */
public record ProductRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
        String name,

        @NotBlank(message = "El código de barras es obligatorio")
        @Size(max = 32, message = "El código de barras admite hasta 32 caracteres")
        String barcode,

        @NotNull(message = "La categoría es obligatoria")
        Long categoryId,

        @NotNull(message = "La unidad de medida es obligatoria")
        UnitOfMeasure unitOfMeasure,

        @NotNull(message = "El precio de compra es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio de compra no puede ser negativo")
        BigDecimal purchasePrice,

        @NotNull(message = "El precio de venta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio de venta debe ser mayor que cero")
        BigDecimal salePrice,

        @PositiveOrZero(message = "La existencia mínima no puede ser negativa")
        Integer minStock,

        boolean confirmBelowCost) {
}
