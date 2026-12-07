package mx.navostock.sale.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import mx.navostock.sale.model.PaymentMethod;
import mx.navostock.sale.model.Sale;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a las ventas del establecimiento actual.
 */
public interface SaleRepository extends JpaRepository<Sale, Long> {

    @EntityGraph(attributePaths = {"items", "cashier"})
    Optional<Sale> findByFolio(String folio);

    /**
     * Totales de una caja por método de pago, calculados en la base de datos con una sola consulta (HU-05 CA4).
     */
    @Query("SELECT s.paymentMethod AS method, COUNT(s) AS sales, SUM(s.total) AS total FROM Sale s "
            + "WHERE s.cashSession.id = :sessionId GROUP BY s.paymentMethod")
    List<PaymentTotalView> totalsByPaymentMethod(@Param("sessionId") Long sessionId);

    /**
     * Total vendido por método de pago en una caja.
     */
    interface PaymentTotalView {

        PaymentMethod getMethod();

        Long getSales();

        BigDecimal getTotal();
    }
}
