package br.com.loghub.api.dto;

import java.time.LocalDateTime;

import br.com.loghub.api.entity.User;
import br.com.loghub.api.enums.UserStatus;
import lombok.Data;

@Data
public class UserResponseDTO {
    private Long id;
    private String email;
    private String cpf;
    private String firstName;
    private String lastName;
    private String role;
    private UserStatus status;
    private String phone;
    private String address;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime inactivatedAt;
    private boolean mustChangePassword;
    private boolean accountLocked;

    public UserResponseDTO(User user) {
        this.id = user.getId();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
        this.cpf = user.getCpf();
        this.email = user.getEmail();
        this.role = user.getRole().name();
        this.status = user.getStatus();
        this.phone = user.getPhone();
        this.address = user.getAddress();
        this.createdAt = user.getCreatedAt();
        this.updatedAt = user.getUpdatedAt();
        this.inactivatedAt = user.getInactivatedAt();
        this.mustChangePassword = user.isMustChangePassword();
        this.accountLocked = user.isAccountLocked();
    }
}
