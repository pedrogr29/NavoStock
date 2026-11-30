package mx.navostock.product.model;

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

/**
 * Producto del catálogo del establecimiento. Se registra activo y con existencia 0 (HU-02 CA1).
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 32)
    private String barcode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UnitOfMeasure unitOfMeasure;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal purchasePrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal salePrice;

    private Integer minStock;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private boolean active = true;

    protected Product() {
    }

    public Product(String name, String barcode, Category category, UnitOfMeasure unitOfMeasure,
            BigDecimal purchasePrice, BigDecimal salePrice, Integer minStock) {
        this.name = name;
        this.barcode = barcode;
        this.category = category;
        this.unitOfMeasure = unitOfMeasure;
        this.purchasePrice = purchasePrice;
        this.salePrice = salePrice;
        this.minStock = minStock;
    }

    /**
     * Indica si la existencia está por debajo del mínimo configurado.
     */
    public boolean isLowStock() {
        return minStock != null && stock < minStock;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBarcode() {
        return barcode;
    }

    public Category getCategory() {
        return category;
    }

    public UnitOfMeasure getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public Integer getMinStock() {
        return minStock;
    }

    public int getStock() {
        return stock;
    }

    public boolean isActive() {
        return active;
    }
}
