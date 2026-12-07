package mx.navostock.cash.controller;

import jakarta.validation.Valid;
import java.util.List;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashCutResponse;
import mx.navostock.cash.dto.CashSessionResponse;
import mx.navostock.cash.dto.CloseCashSessionRequest;
import mx.navostock.cash.dto.OpenCashSessionRequest;
import mx.navostock.cash.service.CashSessionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
 * Apertura, consulta y cierre de la caja del cajero (HU-04 y HU-05) y consulta de cortes para el supervisor.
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

    @PostMapping("/current/close")
    public CashCutResponse close(@Valid @RequestBody CloseCashSessionRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return cashSessionService.close(user, request.countedCash());
    }

    @GetMapping("/cuts")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    public List<CashCutResponse> cuts() {
        return cashSessionService.findCuts();
    }

    @GetMapping("/cuts/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
    public CashCutResponse cut(@PathVariable Long id) {
        return cashSessionService.findCut(id);
    }
}
