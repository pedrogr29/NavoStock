package mx.navostock.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Credenciales capturadas en la pantalla de inicio de sesión.
 */
public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio") String username,
        @NotBlank(message = "La contraseña es obligatoria") String password) {
}
