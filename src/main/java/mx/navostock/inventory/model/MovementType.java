package mx.navostock.inventory.model;

/**
 * Tipos de movimiento de inventario que aparecen en el historial del producto (HU-06 CA3).
 */
public enum MovementType {
    ENTRY("Entrada"),
    SALE("Venta");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
