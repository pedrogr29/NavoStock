package mx.navostock.settings.repository;

import mx.navostock.settings.model.StoreSettings;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la configuración del establecimiento actual.
 */
public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Long> {
}
