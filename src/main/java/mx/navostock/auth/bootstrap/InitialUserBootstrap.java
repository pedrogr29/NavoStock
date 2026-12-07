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
 * Crea los usuarios de prueba admin, supervisor y cajero en cada establecimiento que todavía no los tenga.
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
        String hash = passwordEncoder.encode(initialPassword);
        createIfMissing(new User("admin", hash, "Administrador", Role.ADMIN), tenant);
        createIfMissing(new User("supervisor", hash, "Supervisor de prueba", Role.SUPERVISOR), tenant);
        createIfMissing(new User("cajero", hash, "Cajero de prueba", Role.CASHIER), tenant);
    }

    private void createIfMissing(User user, TenantInfo tenant) {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            return;
        }
        userRepository.save(user);
        LOGGER.info("Usuario inicial {} creado en {}", user.getUsername(), tenant.subdomain());
    }
}
