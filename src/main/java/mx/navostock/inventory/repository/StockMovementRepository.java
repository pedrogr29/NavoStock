package mx.navostock.inventory.repository;

import java.util.List;
import mx.navostock.inventory.model.StockMovement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso al historial de movimientos de existencias del establecimiento actual.
 */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @EntityGraph(attributePaths = {"user", "product"})
    List<StockMovement> findTop50ByProductIdOrderByCreatedAtDescIdDesc(Long productId);
}
