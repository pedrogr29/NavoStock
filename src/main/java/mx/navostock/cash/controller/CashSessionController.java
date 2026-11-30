package mx.navostock.cash.controller;

import jakarta.validation.Valid;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashSessionResponse;
import mx.navostock.cash.dto.OpenCashSessionRequest;
import mx.navostock.cash.service.CashSessionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Apertura y consulta de la caja del cajero (HU-04).
 */
@RestController
@RequestMapping("/api/v1/cash-sessions")
@PreAuthorize("hasAnyRole('CASHIER', 'ADMIN')")
public class CashSessionController {

    private final CashSessionService cashSessionService;

    public CashSessionController(CashSessionService cashSessionService) {
        this.cashSessionService = cashSessionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CashSessionResponse open(@Valid @RequestBody OpenCashSessionRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return cashSessionService.open(user, request.initialCash());
    }

    @GetMapping("/current")
    public ResponseEntity<CashSessionResponse> current(@AuthenticationPrincipal AuthenticatedUser user) {
        return cashSessionService.findOpen(user)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
