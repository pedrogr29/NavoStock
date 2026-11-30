package mx.navostock.audit.repository;

import mx.navostock.audit.model.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la bitácora de auditoría.
 */
public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
}
