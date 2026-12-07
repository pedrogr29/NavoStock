package mx.navostock.product.dto;

import java.math.BigDecimal;
import mx.navostock.product.model.Product;

/**
 * Producto tal como lo muestra el catálogo.
 */
public record ProductResponse(
        Long id,
        String name,
        String barcode,
        String category,
        String unitOfMeasure,
        BigDecimal purchasePrice,
        BigDecimal salePrice,
        Integer minStock,
        int stock,
        boolean active,
        boolean lowStock,
        Long categoryId,
        String unitOfMeasureCode) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getBarcode(),
                product.getCategory().getName(),
                product.getUnitOfMeasure().getLabel(),
                product.getPurchasePrice(),
                product.getSalePrice(),
                product.getMinStock(),
                product.getStock(),
                product.isActive(),
                product.isLowStock(),
                product.getCategory().getId(),
                product.getUnitOfMeasure().name());
    }
}
