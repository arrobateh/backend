package br.com.loghub.api.dto;


import br.com.loghub.api.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserRequestDTO {

    @NotBlank(message = "First name is required.")
    private String firstName;

    @NotBlank(message = "Last name is required.")
    private String lastName;

    @NotBlank(message = "Email is required.")
    @Email(message = "Email must be valid.")
    private String email;

    @NotBlank(message = "CPF is required.")
    @Pattern(regexp = "\\d{11}", message = "CPF must be 11 digits.")
    private String cpf;

    @NotBlank(message = "Password is required.")
    private String password;

    @NotNull(message = "Role is required.")
    private Role role;

    @NotBlank(message = "Phone is required.")
    private String phone;

    @NotBlank(message = "Address is required.")
    private String address;
}
