package mx.navostock.product.dto;

import mx.navostock.product.model.Category;

/**
 * Categoría para las listas de selección.
 */
public record CategoryResponse(Long id, String name) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName());
    }
}
