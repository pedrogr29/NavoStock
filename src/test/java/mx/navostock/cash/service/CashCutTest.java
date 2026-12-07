package mx.navostock.cash.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.cash.dto.CashCutResponse;
import mx.navostock.cash.model.CashSession;
import mx.navostock.cash.model.CashSessionStatus;
import mx.navostock.cash.repository.CashSessionRepository;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.sale.model.PaymentMethod;
import mx.navostock.sale.repository.SaleRepository;
import mx.navostock.sale.repository.SaleRepository.PaymentTotalView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CashCutTest {

    private static final Instant OPENED = Instant.parse("2026-12-01T15:00:00Z");
    private static final Instant CLOSED = Instant.parse("2026-12-01T23:00:00Z");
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

    private CashSessionService service;
    private CashSession session;

    @BeforeEach
    void setUp() {
        service = new CashSessionService(cashSessionRepository, userRepository, saleRepository, auditService,
                Clock.fixed(CLOSED, ZoneOffset.UTC));
        session = new CashSession(new User("luis.ramirez", "hash", "Luis Ramírez", Role.CASHIER), 1,
                new BigDecimal("500.00"), OPENED);
        ReflectionTestUtils.setField(session, "id", 4L);
    }

    private static PaymentTotalView cash(long sales, String total) {
        return new PaymentTotalView() {
            @Override
            public PaymentMethod getMethod() {
                return PaymentMethod.CASH;
            }

            @Override
            public Long getSales() {
                return sales;
            }

            @Override
            public BigDecimal getTotal() {
                return new BigDecimal(total);
            }
        };
    }

    private void givenOpenSessionWithSales() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.of(session));
        when(saleRepository.totalsByPaymentMethod(4L)).thenReturn(List.of(cash(3, "245.50")));
    }

    @Test
    @DisplayName("HU-05 CA1: el cierre calcula el efectivo esperado, la diferencia y cierra la caja")
    void cierreCuadrado() {
        givenOpenSessionWithSales();

        CashCutResponse cut = service.close(LUIS, new BigDecimal("745.50"));

        assertThat(cut.expectedCash()).isEqualByComparingTo("745.50");
        assertThat(cut.difference()).isEqualByComparingTo("0");
        assertThat(cut.result()).isEqualTo("Cuadrada");
        assertThat(cut.closedAt()).isEqualTo(CLOSED);
        assertThat(session.getStatus()).isEqualTo(CashSessionStatus.CLOSED);
        verify(auditService).record(eq("CASH_SESSION_CLOSED"), eq("luis.ramirez"), anyString());
    }

    @Test
    @DisplayName("HU-05 CA2: una diferencia distinta de 0 marca el corte «Con diferencia»")
    void cierreConDiferencia() {
        givenOpenSessionWithSales();

        CashCutResponse cut = service.close(LUIS, new BigDecimal("700.00"));

        assertThat(cut.difference()).isEqualByComparingTo("-45.50");
        assertThat(cut.result()).isEqualTo("Con diferencia");
    }

    @Test
    void sinCajaAbiertaNoSePuedeCerrar() {
        when(cashSessionRepository.findFirstByCashierIdAndStatus(7L, CashSessionStatus.OPEN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.close(LUIS, BigDecimal.TEN))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("CASH_SESSION_NOT_OPEN");
    }

    @Test
    @DisplayName("HU-05 CA2 y CA4: el supervisor ve los cortes con sus totales por método de pago")
    void listaYDetalleDeCortes() {
        session.close(new BigDecimal("700.00"), new BigDecimal("245.50"), CLOSED);
        when(cashSessionRepository.findTop50ByStatusOrderByClosedAtDesc(CashSessionStatus.CLOSED))
                .thenReturn(List.of(session));
        when(cashSessionRepository.findByIdAndStatus(4L, CashSessionStatus.CLOSED)).thenReturn(Optional.of(session));
        when(saleRepository.totalsByPaymentMethod(4L)).thenReturn(List.of(cash(3, "245.50")));

        List<CashCutResponse> cuts = service.findCuts();
        CashCutResponse detail = service.findCut(4L);

        assertThat(cuts).singleElement().extracting(CashCutResponse::result).isEqualTo("Con diferencia");
        assertThat(detail.totalsByMethod()).singleElement().satisfies(total -> {
            assertThat(total.method()).isEqualTo("Efectivo");
            assertThat(total.sales()).isEqualTo(3);
            assertThat(total.total()).isEqualByComparingTo("245.50");
        });
    }

    @Test
    void corteInexistenteSeRechaza() {
        when(cashSessionRepository.findByIdAndStatus(99L, CashSessionStatus.CLOSED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findCut(99L))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("CASH_CUT_NOT_FOUND");
    }
}
