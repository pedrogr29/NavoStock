package mx.navostock.inventory.dto;

import java.time.Instant;
import mx.navostock.inventory.model.StockMovement;

/**
 * Renglón del historial de existencias de un producto (HU-06 CA3).
 */
public record StockMovementResponse(
        Long id,
        String product,
        String type,
        int quantity,
        int stockAfter,
        String user,
        String note,
        Instant createdAt) {

    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getProduct().getName(),
                movement.getType().getLabel(),
                movement.getQuantity(),
                movement.getStockAfter(),
                movement.getUser().getFullName(),
                movement.getNote(),
                movement.getCreatedAt());
    }
}
