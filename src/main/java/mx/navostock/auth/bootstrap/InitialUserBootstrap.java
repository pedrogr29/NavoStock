package mx.navostock.auth.bootstrap;

import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.tenant.context.TenantContext;
import mx.navostock.tenant.context.TenantRegistry;
import mx.navostock.tenant.model.TenantInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea el administrador y el cajero iniciales en los establecimientos que aún no tienen usuarios.
 * Solo actúa si se define la variable de entorno NAVO_INITIAL_PASSWORD.
 */
@Component
public class InitialUserBootstrap implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(InitialUserBootstrap.class);

    private final TenantRegistry tenantRegistry;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialPassword;

    public InitialUserBootstrap(TenantRegistry tenantRegistry, UserRepository userRepository,
            PasswordEncoder passwordEncoder, @Value("${navostock.initial-password:}") String initialPassword) {
        this.tenantRegistry = tenantRegistry;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialPassword = initialPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (initialPassword.isBlank()) {
            return;
        }
        for (TenantInfo tenant : tenantRegistry.findAll()) {
            TenantContext.set(tenant);
            try {
                createInitialUsers(tenant);
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void createInitialUsers(TenantInfo tenant) {
        if (userRepository.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(initialPassword);
        userRepository.save(new User("admin", hash, "Administrador", Role.ADMIN));
        userRepository.save(new User("cajero", hash, "Cajero de prueba", Role.CASHIER));
        LOGGER.info("Usuarios iniciales creados en {}", tenant.subdomain());
    }
}
