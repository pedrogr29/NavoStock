package mx.navostock.product.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Nuevo estado del producto: activo o desactivado (HU-12).
 */
public record ProductStatusRequest(
        @NotNull(message = "Indica si el producto queda activo")
        Boolean active) {
}
