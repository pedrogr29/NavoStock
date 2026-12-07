package mx.navostock.settings.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Ancho de papel del ticket en milímetros: 58 u 80 (HU-07 CA2).
 */
public record TicketSettingsRequest(
        @NotNull(message = "El ancho de papel es obligatorio")
        Integer ticketWidthMm) {
}
