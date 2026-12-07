package mx.navostock.product.controller;

import jakarta.validation.Valid;
import java.util.List;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.product.dto.ProductRequest;
import mx.navostock.product.dto.ProductStatusRequest;
import mx.navostock.product.dto.ProductResponse;
import mx.navostock.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catálogo de productos. Solo el administrador registra productos (HU-02).
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductResponse> list() {
        return productService.findAll();
    }

    @GetMapping("/barcode/{barcode}")
    public ProductResponse findByBarcode(@PathVariable String barcode) {
        return productService.findForSale(barcode);
    }

    @GetMapping("/search")
    public List<ProductResponse> search(@RequestParam(name = "q", defaultValue = "") String text) {
        return productService.search(text);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return productService.create(request, user.username());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return productService.update(id, request, user.username());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ProductStatusRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return productService.changeStatus(id, request.active(), user.username());
    }
}
