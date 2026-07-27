package br.com.loghub.api.controller;

import br.com.loghub.api.dto.StatusChangeDTO;
import br.com.loghub.api.dto.UserRequestDTO;
import br.com.loghub.api.dto.UserResponseDTO;
import br.com.loghub.api.dto.UserUpdateDTO;
import br.com.loghub.api.enums.Role;
import br.com.loghub.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "Endpoints for users management")
public class UserController {

    private final UserService userService;

    @PostMapping
    @Operation(summary = "Create user", description = "Creates a new user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid user data or email/CPF already registered"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody UserRequestDTO dto) {
        UserResponseDTO response = userService.createUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List users", description = "Lists users with optional filters and pagination")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Page<UserResponseDTO>> findAll(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Role role,
        @RequestParam(required = false) String status,
        @PageableDefault(page = 0, size = 8, sort = "firstName", direction = Sort.Direction.ASC) Pageable pageable){
            return ResponseEntity.ok(userService.findAll(name, role, status, pageable));
        };

    @PatchMapping("/{id}/change-status")
    @Operation(summary = "Change user status", description = "Activates or deactivates a user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User status changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status data"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<UserResponseDTO> changeStatus(@PathVariable Long id,
            @Valid @RequestBody StatusChangeDTO statusDTO) {
        UserResponseDTO response = userService.changeStatus(id, statusDTO.getNewStatus());
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update user", description = "Partially updates an existing user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid user data"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<UserResponseDTO> patchUser(@PathVariable Long id,
            @Valid @RequestBody UserUpdateDTO updateDTO) {
        UserResponseDTO response = userService.patchUser(id, updateDTO);
        return ResponseEntity.ok(response);
    }

}
