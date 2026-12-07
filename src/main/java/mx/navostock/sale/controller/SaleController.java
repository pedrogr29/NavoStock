package mx.navostock.sale.controller;

import jakarta.validation.Valid;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.sale.dto.SaleRequest;
import mx.navostock.sale.dto.TicketResponse;
import mx.navostock.sale.service.SaleService;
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
 * Punto de venta (HU-03) y tickets (HU-07).
 */
@RestController
@RequestMapping("/api/v1/sales")
@PreAuthorize("hasAnyRole('CASHIER', 'ADMIN')")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse register(@Valid @RequestBody SaleRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return saleService.register(request, user);
    }

    @GetMapping("/{folio}")
    public TicketResponse ticket(@PathVariable String folio) {
        return saleService.findTicket(folio);
    }

    @PostMapping("/{folio}/reprint")
    public TicketResponse reprint(@PathVariable String folio, @AuthenticationPrincipal AuthenticatedUser user) {
        return saleService.reprint(folio, user.username());
    }
}
