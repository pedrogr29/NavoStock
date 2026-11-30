package mx.navostock.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Valida credenciales y aplica el bloqueo temporal tras varios intentos fallidos (HU-01).
 */
@Service
public class AuthService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final Clock clock;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AuditService auditService, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.clock = clock;
    }

    /**
     * Devuelve el usuario si las credenciales son válidas. El mensaje de error no indica qué dato falló.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthenticatedUser authenticate(String username, String password) {
        User user = userRepository.findByUsername(username.trim()).orElseThrow(AuthService::invalidCredentials);
        Instant now = clock.instant();
        if (user.isLockedAt(now)) {
            throw accountLocked();
        }
        if (!user.isActive() || !passwordEncoder.matches(password, user.getPasswordHash())) {
            registerFailedAttempt(user, now);
            throw invalidCredentials();
        }
        user.resetFailedAttempts();
        auditService.record("LOGIN_SUCCESS", user.getUsername(), "Inicio de sesión correcto");
        return AuthenticatedUser.from(user);
    }

    private void registerFailedAttempt(User user, Instant now) {
        boolean locked = user.registerFailedAttempt(now, MAX_FAILED_ATTEMPTS, LOCK_DURATION);
        if (locked) {
            auditService.record("LOGIN_LOCKED", user.getUsername(),
                    "Cuenta bloqueada 15 minutos por " + MAX_FAILED_ATTEMPTS + " intentos fallidos");
        }
    }

    private static BusinessException invalidCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Usuario o contraseña incorrectos.");
    }

    private static BusinessException accountLocked() {
        return new BusinessException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                "La cuenta está bloqueada por intentos fallidos. Intenta de nuevo en 15 minutos.");
    }
}
