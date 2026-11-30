package mx.navostock.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import mx.navostock.audit.model.AuditEvent;
import mx.navostock.audit.repository.AuditEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00Z");

    @Mock
    private AuditEventRepository auditEventRepository;

    @Test
    void guardaElEventoConUsuarioYFecha() {
        AuditService service = new AuditService(auditEventRepository, Clock.fixed(NOW, ZoneOffset.UTC));

        service.record("LOGIN_LOCKED", "maria.lopez", "Cuenta bloqueada");

        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventRepository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("LOGIN_LOCKED");
        assertThat(captor.getValue().getUsername()).isEqualTo("maria.lopez");
        assertThat(captor.getValue().getOccurredAt()).isEqualTo(NOW);
    }

    @Test
    void recortaDetallesDemasiadoLargos() {
        AuditService service = new AuditService(auditEventRepository, Clock.fixed(NOW, ZoneOffset.UTC));

        service.record("PRODUCT_CREATED", "maria.lopez", "x".repeat(300));

        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventRepository).save(captor.capture());
        assertThat(captor.getValue().getDetail()).hasSize(255);
    }
}
