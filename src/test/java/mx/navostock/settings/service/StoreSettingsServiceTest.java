package mx.navostock.settings.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.settings.model.StoreSettings;
import mx.navostock.settings.repository.StoreSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StoreSettingsServiceTest {

    @Mock
    private StoreSettingsRepository storeSettingsRepository;

    @Mock
    private AuditService auditService;

    private StoreSettingsService service;

    @BeforeEach
    void setUp() {
        service = new StoreSettingsService(storeSettingsRepository, auditService);
    }

    @Test
    void sinConfiguracionUsaOchentaMilimetros() {
        when(storeSettingsRepository.findById(StoreSettings.SINGLE_ID)).thenReturn(Optional.empty());

        assertThat(service.getTicketSettings().ticketWidthMm()).isEqualTo(80);
    }

    @Test
    @DisplayName("HU-07 CA2: el establecimiento configura el ticket de 58 mm")
    void configuraTicketDeCincuentaYOchoMilimetros() {
        StoreSettings settings = new StoreSettings(80);
        when(storeSettingsRepository.findById(StoreSettings.SINGLE_ID)).thenReturn(Optional.of(settings));

        service.updateTicketWidth(58, "maria.lopez");

        assertThat(settings.getTicketWidthMm()).isEqualTo(58);
        verify(storeSettingsRepository).save(settings);
        verify(auditService).record(eq("TICKET_WIDTH_CHANGED"), eq("maria.lopez"), anyString());
    }

    @Test
    @DisplayName("HU-07 CA2: solo se admiten anchos de 58 u 80 mm")
    void rechazaOtrosAnchos() {
        assertThatThrownBy(() -> service.updateTicketWidth(70, "maria.lopez"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("INVALID_TICKET_WIDTH");
        verify(storeSettingsRepository, never()).save(any(StoreSettings.class));
    }
}
