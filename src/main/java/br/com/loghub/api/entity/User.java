package br.com.loghub.api.entity;

import java.time.LocalDateTime;

import br.com.loghub.api.enums.Role;
import br.com.loghub.api.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tb_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 15)
    private String phone;

    @Column(nullable = false, length = 255)
    private String password;

    // Perfil autorizado com o Token JWT
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    // A troca de senha é obrigatória após primeiro acesso
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    // Tratamento para mitigar BFA
    @Column(name = "account_locked", nullable = false)
    private boolean accountLocked = false;

    @Column(name = "inactivated_at")
    private LocalDateTime inactivatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public void updateName(String firstName, String lastName) {
        if (firstName != null) this.firstName = firstName;
        if (lastName != null) this.lastName = lastName;
    }

    @PrePersist
    @PreUpdate
    private void syncFullName() {
        this.fullName = this.firstName + " " + this.lastName;
    }
    
}
