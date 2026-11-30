package mx.navostock.auth.repository;

import java.util.Optional;
import mx.navostock.auth.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a los empleados del establecimiento actual.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);
}
