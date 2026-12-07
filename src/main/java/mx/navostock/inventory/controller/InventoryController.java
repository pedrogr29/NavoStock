package mx.navostock.inventory.controller;

import jakarta.validation.Valid;
import java.util.List;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.inventory.dto.StockEntryRequest;
import mx.navostock.inventory.dto.StockMovementResponse;
import mx.navostock.inventory.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entradas de inventario e historial de existencias. Las registra el supervisor o el administrador (HU-06).
 */
@RestController
@RequestMapping("/api/v1/inventory")
@PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse registerEntry(@Valid @RequestBody StockEntryRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return inventoryService.registerEntry(request, user);
    }

    @GetMapping("/products/{productId}/movements")
    public List<StockMovementResponse> history(@PathVariable Long productId) {
        return inventoryService.history(productId);
    }
}
