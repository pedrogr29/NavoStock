package mx.navostock.settings.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Configuración del establecimiento. Hay un solo registro, con id 1.
 */
@Entity
@Table(name = "store_settings")
public class StoreSettings {

    public static final long SINGLE_ID = 1L;

    @Id
    private Long id;

    @Column(nullable = false)
    private int ticketWidthMm;

    protected StoreSettings() {
    }

    public StoreSettings(int ticketWidthMm) {
        this.id = SINGLE_ID;
        this.ticketWidthMm = ticketWidthMm;
    }

    public Long getId() {
        return id;
    }

    public int getTicketWidthMm() {
        return ticketWidthMm;
    }

    public void setTicketWidthMm(int ticketWidthMm) {
        this.ticketWidthMm = ticketWidthMm;
    }
}
