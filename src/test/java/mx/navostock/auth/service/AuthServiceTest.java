package mx.navostock.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import mx.navostock.audit.service.AuditService;
import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import mx.navostock.auth.repository.UserRepository;
import mx.navostock.auth.security.AuthenticatedUser;
import mx.navostock.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T15:00:00Z");
    private static final String PASSWORD = "NavoStock2026!";

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private User user;

    @BeforeEach
    void setUp() {
        user = new User("maria.lopez", passwordEncoder.encode(PASSWORD), "María López", Role.ADMIN);
    }

    private AuthService serviceAt(Instant instant) {
        return new AuthService(userRepository, passwordEncoder, auditService, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("HU-01 CA1: credenciales válidas devuelven el usuario con su rol")
    void credencialesValidasDevuelvenElUsuario() {
        when(userRepository.findByUsername("maria.lopez")).thenReturn(Optional.of(user));

        AuthenticatedUser result = serviceAt(NOW).authenticate("maria.lopez", PASSWORD);

        assertThat(result.username()).isEqualTo("maria.lopez");
        assertThat(result.authorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        verify(auditService).record(eq("LOGIN_SUCCESS"), eq("maria.lopez"), anyString());
    }

    @Test
    @DisplayName("HU-01 CA2: contraseña incorrecta muestra un mensaje genérico")
    void contrasenaIncorrectaMuestraMensajeGenerico() {
        when(userRepository.findByUsername("maria.lopez")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> serviceAt(NOW).authenticate("maria.lopez", "otra"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Usuario o contraseña incorrectos.");
        assertThat(user.getFailedAttempts()).isEqualTo(1);
    }

    @Test
    @DisplayName("HU-01 CA2: usuario inexistente recibe el mismo mensaje")
    void usuarioInexistenteRecibeElMismoMensaje() {
        when(userRepository.findByUsername("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(NOW).authenticate("nadie", PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Usuario o contraseña incorrectos.");
    }

    @Test
    @DisplayName("HU-01 CA3: cinco intentos fallidos bloquean la cuenta 15 minutos")
    void cincoIntentosFallidosBloqueanLaCuenta() {
        when(userRepository.findByUsername("maria.lopez")).thenReturn(Optional.of(user));
        AuthService service = serviceAt(NOW);
        for (int attempt = 0; attempt < AuthService.MAX_FAILED_ATTEMPTS; attempt++) {
            assertThatThrownBy(() -> service.authenticate("maria.lopez", "otra"))
                    .isInstanceOf(BusinessException.class);
        }

        assertThatThrownBy(() -> service.authenticate("maria.lopez", PASSWORD))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("ACCOUNT_LOCKED");
        assertThat(user.getLockedUntil()).isEqualTo(NOW.plus(AuthService.LOCK_DURATION));
        verify(auditService).record(eq("LOGIN_LOCKED"), eq("maria.lopez"), anyString());
    }

    @Test
    @DisplayName("HU-01 CA3: pasados 15 minutos la cuenta se desbloquea")
    void pasadosQuinceMinutosLaCuentaSeDesbloquea() {
        when(userRepository.findByUsername("maria.lopez")).thenReturn(Optional.of(user));
        for (int attempt = 0; attempt < AuthService.MAX_FAILED_ATTEMPTS; attempt++) {
            user.registerFailedAttempt(NOW, AuthService.MAX_FAILED_ATTEMPTS, AuthService.LOCK_DURATION);
        }

        AuthenticatedUser result = serviceAt(NOW.plus(AuthService.LOCK_DURATION)).authenticate("maria.lopez", PASSWORD);

        assertThat(result.username()).isEqualTo("maria.lopez");
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    @DisplayName("HU-10 CA3: un usuario desactivado no puede iniciar sesión")
    void usuarioDesactivadoNoPuedeIniciarSesion() {
        user.setActive(false);
        when(userRepository.findByUsername("maria.lopez")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> serviceAt(NOW).authenticate("maria.lopez", PASSWORD))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("INVALID_CREDENTIALS");
        verify(auditService, never()).record(eq("LOGIN_SUCCESS"), anyString(), anyString());
    }
}
