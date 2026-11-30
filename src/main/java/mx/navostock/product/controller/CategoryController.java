package mx.navostock.product.controller;

import java.util.List;
import mx.navostock.product.dto.CategoryResponse;
import mx.navostock.product.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Categorías disponibles para clasificar productos.
 */
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final ProductService productService;

    public CategoryController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return productService.findCategories();
    }
}
