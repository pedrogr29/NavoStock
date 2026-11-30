package mx.navostock.auth.security;

import java.io.Serializable;
import java.util.List;
import mx.navostock.auth.model.Role;
import mx.navostock.auth.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Usuario con sesión iniciada; se guarda en la sesión HTTP.
 */
public record AuthenticatedUser(Long id, String username, String fullName, Role role) implements Serializable {

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getUsername(), user.getFullName(), user.getRole());
    }

    public List<GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
