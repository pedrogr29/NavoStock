package mx.navostock.audit.service;

import java.time.Clock;
import mx.navostock.audit.model.AuditEvent;
import mx.navostock.audit.repository.AuditEventRepository;
import org.springframework.stereotype.Service;

/**
 * Registra en la bitácora quién hizo una acción sensible y cuándo.
 */
@Service
public class AuditService {

    private static final int MAX_DETAIL_LENGTH = 255;

    private final AuditEventRepository auditEventRepository;
    private final Clock clock;

    public AuditService(AuditEventRepository auditEventRepository, Clock clock) {
        this.auditEventRepository = auditEventRepository;
        this.clock = clock;
    }

    public void record(String eventType, String username, String detail) {
        String safeDetail = detail.length() > MAX_DETAIL_LENGTH ? detail.substring(0, MAX_DETAIL_LENGTH) : detail;
        auditEventRepository.save(new AuditEvent(eventType, username, safeDetail, clock.instant()));
    }
}
