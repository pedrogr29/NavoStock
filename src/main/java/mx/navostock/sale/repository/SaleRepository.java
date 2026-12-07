package mx.navostock.sale.repository;

import java.util.Optional;
import mx.navostock.sale.model.Sale;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a las ventas del establecimiento actual.
 */
public interface SaleRepository extends JpaRepository<Sale, Long> {

    @EntityGraph(attributePaths = {"items", "cashier"})
    Optional<Sale> findByFolio(String folio);
}
