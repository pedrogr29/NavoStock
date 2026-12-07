package mx.navostock.settings.controller;

import jakarta.validation.Valid;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.settings.dto.TicketSettingsRequest;
import mx.navostock.settings.dto.TicketSettingsResponse;
import mx.navostock.settings.service.StoreSettingsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuración del ticket. Cualquier empleado la consulta; solo el administrador la cambia.
 */
@RestController
@RequestMapping("/api/v1/settings/ticket")
public class StoreSettingsController {

    private final StoreSettingsService storeSettingsService;

    public StoreSettingsController(StoreSettingsService storeSettingsService) {
        this.storeSettingsService = storeSettingsService;
    }

    @GetMapping
    public TicketSettingsResponse get() {
        return storeSettingsService.getTicketSettings();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TicketSettingsResponse update(@Valid @RequestBody TicketSettingsRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return storeSettingsService.updateTicketWidth(request.ticketWidthMm(), user.username());
    }
}
