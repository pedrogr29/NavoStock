package mx.navostock.sale.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import mx.navostock.auth.model.User;
import mx.navostock.cash.model.CashSession;
import mx.navostock.product.model.Product;

/**
 * Venta cobrada en una caja abierta (HU-03). El folio se asigna al guardarla: V-000001, V-000002…
 */
@Entity
@Table(name = "sales")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 20)
    private String folio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cash_session_id")
    private CashSession cashSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cashier_id")
    private User cashier;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amountReceived = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal changeAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    private List<SaleItem> items = new ArrayList<>();

    protected Sale() {
    }

    public Sale(CashSession cashSession, User cashier, PaymentMethod paymentMethod, Instant createdAt) {
        this.cashSession = cashSession;
        this.cashier = cashier;
        this.paymentMethod = paymentMethod;
        this.createdAt = createdAt;
    }

    /**
     * Agrega un producto con su precio de venta actual y recalcula el total.
     */
    public void addItem(Product product, int quantity) {
        SaleItem item = new SaleItem(this, product, quantity);
        items.add(item);
        total = total.add(item.getSubtotal());
    }

    /**
     * Registra el efectivo recibido y calcula el cambio. El servicio valida antes que alcance para el total.
     */
    public void registerPayment(BigDecimal received) {
        this.amountReceived = received;
        this.changeAmount = received.subtract(total);
    }

    /**
     * Asigna el folio a partir del identificador generado por la base de datos.
     */
    public void assignFolio() {
        this.folio = String.format("V-%06d", id);
    }

    public Long getId() {
        return id;
    }

    public String getFolio() {
        return folio;
    }

    public CashSession getCashSession() {
        return cashSession;
    }

    public User getCashier() {
        return cashier;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public BigDecimal getAmountReceived() {
        return amountReceived;
    }

    public BigDecimal getChangeAmount() {
        return changeAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<SaleItem> getItems() {
        return List.copyOf(items);
    }
}
