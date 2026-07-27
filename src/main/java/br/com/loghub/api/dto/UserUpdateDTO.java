package br.com.loghub.api.dto;

import br.com.loghub.api.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserUpdateDTO {

    private String firstName;
    
    private String lastName;
    
    @Email(message = "Email must be valid.")
    private String email;
    
    private String address;
    
    private String phone;

    private Role role;
}