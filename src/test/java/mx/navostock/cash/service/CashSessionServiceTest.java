package mx.navostock.cash.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashSessionResponse;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.sale.repository.SaleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CashSessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T14:02:00Z");
    private static final AuthenticatedUser LUIS = new AuthenticatedUser(7L, "luis.ramirez", "Luis Ramírez",
            Role.CASHIER);

    @Mock
    private CashSessionRepository cashSessionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private AuditService auditService;

    private final User luisEntity = new User("luis.ramirez", "hash", "Luis Ramírez", Role.CASHIER);
    private CashSessionService service;

    @BeforeEach
    void setUp() {
        service = new CashSessionService(cashSessionRepository, userRepository, saleRepository, auditService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("HU-04 CA1: la caja se abre con fecha, hora, usuario y fondo inicial")
    void abreLaCajaConSuFondoInicial() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(7L)).thenReturn(luisEntity);
        when(cashSessionRepository.save(any(CashSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CashSessionResponse result = service.open(LUIS, new BigDecimal("500.00"));

        assertThat(result.initialCash()).isEqualByComparingTo("500.00");
        assertThat(result.openedAt()).isEqualTo(NOW);
        assertThat(result.cashier()).isEqualTo("Luis Ramírez");
        assertThat(result.status()).isEqualTo("OPEN");
        verify(auditService).record(eq("CASH_SESSION_OPENED"), eq("luis.ramirez"), anyString());
    }

    @Test
    @DisplayName("HU-04 CA2: no se puede abrir una segunda caja")
    void noSePuedeAbrirUnaSegundaCaja() {
        CashSession open = new CashSession(luisEntity, 1, new BigDecimal("500.00"), NOW);
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.of(open));

        assertThatThrownBy(() -> service.open(LUIS, new BigDecimal("300.00")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ya tienes abierta la Caja 1.");
        verify(cashSessionRepository, never()).save(any(CashSession.class));
    }

    @Test
    void consultaLaCajaAbierta() {
        CashSession open = new CashSession(luisEntity, 1, new BigDecimal("500.00"), NOW);
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.of(open));

        assertThat(service.findOpen(LUIS)).isPresent();
    }
}
