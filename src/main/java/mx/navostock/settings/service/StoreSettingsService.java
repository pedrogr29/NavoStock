package mx.navostock.settings.service;

import java.util.Set;
import mx.navostock.audit.service.AuditService;
import mx.navostock.common.exception.BusinessException;
import mx.navostock.settings.dto.TicketSettingsResponse;
import mx.navostock.settings.model.StoreSettings;
import mx.navostock.settings.repository.StoreSettingsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Configuración del establecimiento: por ahora, el ancho de papel del ticket (HU-07 CA2).
 */
@Service
public class StoreSettingsService {

    static final int DEFAULT_TICKET_WIDTH = 80;
    private static final Set<Integer> TICKET_WIDTHS = Set.of(58, 80);

    private final StoreSettingsRepository storeSettingsRepository;
    private final AuditService auditService;

    public StoreSettingsService(StoreSettingsRepository storeSettingsRepository, AuditService auditService) {
        this.storeSettingsRepository = storeSettingsRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public TicketSettingsResponse getTicketSettings() {
        return new TicketSettingsResponse(ticketWidthMm());
    }

    /**
     * Devuelve el ancho de papel configurado, o 80 mm si el establecimiento aún no lo configura.
     */
    @Transactional(readOnly = true)
    public int ticketWidthMm() {
        return storeSettingsRepository.findById(StoreSettings.SINGLE_ID)
                .map(StoreSettings::getTicketWidthMm)
                .orElse(DEFAULT_TICKET_WIDTH);
    }

    /**
     * Cambia el ancho de papel del ticket. Solo se admiten 58 y 80 mm.
     */
    @Transactional
    public TicketSettingsResponse updateTicketWidth(int widthMm, String username) {
        if (!TICKET_WIDTHS.contains(widthMm)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_TICKET_WIDTH",
                    "El ancho de papel debe ser de 58 u 80 mm.");
        }
        StoreSettings settings = storeSettingsRepository.findById(StoreSettings.SINGLE_ID)
                .orElseGet(() -> new StoreSettings(widthMm));
        settings.setTicketWidthMm(widthMm);
        storeSettingsRepository.save(settings);
        auditService.record("TICKET_WIDTH_CHANGED", username, "Ancho de ticket: " + widthMm + " mm");
        return new TicketSettingsResponse(widthMm);
    }
}
