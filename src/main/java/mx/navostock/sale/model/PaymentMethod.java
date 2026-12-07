package mx.navostock.sale.model;

/**
 * Formas de pago. En el MVP solo se cobra en efectivo (HU-03 CA2).
 */
public enum PaymentMethod {
    CASH("Efectivo");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
