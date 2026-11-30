package mx.navostock.product.model;

/**
 * Unidad en la que se vende un producto.
 */
public enum UnitOfMeasure {
    PIECE("Pieza"),
    KILOGRAM("Kilogramo"),
    LITER("Litro");

    private final String label;

    UnitOfMeasure(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
