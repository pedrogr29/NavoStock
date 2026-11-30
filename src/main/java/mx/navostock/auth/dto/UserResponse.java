package mx.navostock.auth.dto;

import mx.navostock.auth.security.AuthenticatedUser;

/**
 * Datos del usuario con sesión iniciada que necesita el frontend.
 */
public record UserResponse(String username, String fullName, String role) {

    public static UserResponse from(AuthenticatedUser user) {
        return new UserResponse(user.username(), user.fullName(), user.role().name());
    }
}
