package br.com.loghub.api.repository;

import br.com.loghub.api.entity.User;
import br.com.loghub.api.enums.Role;
import br.com.loghub.api.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

@Query("SELECT u FROM User u WHERE " +
           "(:name IS NULL OR LOWER(u.firstName) LIKE :name OR LOWER(u.lastName) LIKE :name) AND " +
           "(:role IS NULL OR u.role = :role) AND " +
           "(:status IS NULL OR u.status = :status)")
    Page<User> findByFilters(
            @Param("name") String name,
            @Param("role") Role role, // Alterado de String para Role
            @Param("status") UserStatus status,
            Pageable pageable);
}
