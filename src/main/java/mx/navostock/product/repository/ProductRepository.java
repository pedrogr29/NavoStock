package mx.navostock.product.repository;

import java.util.List;
import java.util.Optional;
import mx.navostock.product.model.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso al catálogo de productos del establecimiento actual.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    @EntityGraph(attributePaths = "category")
    List<Product> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByBarcodeAndActiveTrue(String barcode);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop10ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(String name);
}
