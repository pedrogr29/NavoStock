package mx.navostock.cash.model;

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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import mx.navostock.auth.model.User;

/**
 * Turno de caja de un cajero, desde la apertura con su fondo inicial hasta el corte.
 */
@Entity
@Table(name = "cash_sessions")
public class CashSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cashier_id")
    private User cashier;

    @Column(nullable = false)
    private int registerNumber;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal initialCash;

    @Column(nullable = false)
    private Instant openedAt;

    private Instant closedAt;

    @Column(precision = 10, scale = 2)
    private BigDecimal cashSales;

    @Column(precision = 10, scale = 2)
    private BigDecimal expectedCash;

    @Column(precision = 10, scale = 2)
    private BigDecimal countedCash;

    @Column(precision = 10, scale = 2)
    private BigDecimal differenceAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CashSessionStatus status;

    protected CashSession() {
    }

    public CashSession(User cashier, int registerNumber, BigDecimal initialCash, Instant openedAt) {
        this.cashier = cashier;
        this.registerNumber = registerNumber;
        this.initialCash = initialCash;
        this.openedAt = openedAt;
        this.status = CashSessionStatus.OPEN;
    }

    /**
     * Cierra la caja (HU-05 CA1). Efectivo esperado = fondo inicial + ventas en efectivo. Las entradas y salidas
     * de efectivo fuera de una venta no existen en el MVP, así que valen 0.
     */
    public void close(BigDecimal counted, BigDecimal salesInCash, Instant closingTime) {
        this.cashSales = salesInCash;
        this.expectedCash = initialCash.add(salesInCash);
        this.countedCash = counted;
        this.differenceAmount = counted.subtract(expectedCash);
        this.closedAt = closingTime;
        this.status = CashSessionStatus.CLOSED;
    }

    /**
     * Indica si el efectivo contado no coincide con el esperado (HU-05 CA2).
     */
    public boolean hasDifference() {
        return differenceAmount != null && differenceAmount.signum() != 0;
    }

    public BigDecimal getCashSales() {
        return cashSales;
    }

    public BigDecimal getExpectedCash() {
        return expectedCash;
    }

    public BigDecimal getCountedCash() {
        return countedCash;
    }

    public BigDecimal getDifferenceAmount() {
        return differenceAmount;
    }

    public Long getId() {
        return id;
    }

    public User getCashier() {
        return cashier;
    }

    public int getRegisterNumber() {
        return registerNumber;
    }

    public BigDecimal getInitialCash() {
        return initialCash;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public CashSessionStatus getStatus() {
        return status;
    }
}
