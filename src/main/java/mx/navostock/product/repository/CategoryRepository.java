package mx.navostock.product.repository;

import java.util.List;
import mx.navostock.product.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a las categorías de productos.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();
}
