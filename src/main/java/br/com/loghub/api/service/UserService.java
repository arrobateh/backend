package br.com.loghub.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import br.com.loghub.api.dto.UserRequestDTO;
import br.com.loghub.api.dto.UserResponseDTO;
import br.com.loghub.api.dto.UserUpdateDTO;
import br.com.loghub.api.entity.User;
import br.com.loghub.api.enums.Role;
import br.com.loghub.api.enums.UserStatus;
import br.com.loghub.api.exception.BusinessException;
import br.com.loghub.api.exception.ResourceNotFoundException;
import br.com.loghub.api.kafka.producer.AuditEventPublisher;
import br.com.loghub.api.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventPublisher auditEventPublisher;
    private final ObjectMapper objectMapper;

    public UserResponseDTO createUser(UserRequestDTO dto) {
        // Check if email already exists
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("E-mail already registered");
        }

        // Check if CPF already exists
        if (userRepository.existsByCpf(dto.getCpf())) {
            throw new BusinessException("CPF already registered");
        }

        // Create new user
        User user = User.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .cpf(dto.getCpf())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(dto.getRole())
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .status(UserStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .mustChangePassword(true)
                .accountLocked(false)
                .build();

        User savedUser = userRepository.save(user);

        auditEventPublisher.publish(
                "USER_CREATED",
                toJson(Map.of(
                        "userId", String.valueOf(savedUser.getId()))),
                "SUCCESS",
                null);

        return new UserResponseDTO(savedUser);
    }

    public Page<UserResponseDTO> findAll(String name, Role role, String status, Pageable pageable) {
        String nameParam = (name != null && !name.trim().isEmpty())
                ? "%" + name.trim().toLowerCase() + "%"
                : null;

        UserStatus statusEnum = null;
        if (status != null && !status.trim().isEmpty()) {
            try {
                statusEnum = UserStatus.valueOf(status.trim());
            } catch (IllegalArgumentException e) {
                statusEnum = null;
            }
        }

        return userRepository.findByFilters(nameParam, role, statusEnum, pageable)
                .map(UserResponseDTO::new);
    }

    public User findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        return user;
    }

    public UserResponseDTO resetPassword(Long id, String newPassword) {
        User user = findById(id);

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        user.setMustChangePassword(true);

        User savedUser = userRepository.save(user);

        auditEventPublisher.publish(
                "USER_PASSWORD_RESET",
                toJson(Map.of(
                        "userId", String.valueOf(savedUser.getId()))),
                "SUCCESS",
                null);

        return new UserResponseDTO(savedUser);
    }

    public UserResponseDTO changeStatus(Long id, UserStatus newStatus) {
        User user = findById(id);

        if (newStatus == UserStatus.INACTIVE) {
            user.setInactivatedAt(LocalDateTime.now());
        } else {
            user.setInactivatedAt(null);
            user.setUpdatedAt(LocalDateTime.now());
        }

        user.setStatus(newStatus);

        User savedUser = userRepository.save(user);

        auditEventPublisher.publish(
                "USER_STATUS_CHANGED",
                toJson(Map.of(
                        "userId", String.valueOf(savedUser.getId()))),
                "SUCCESS",
                null);

        return new UserResponseDTO(savedUser);
    }

    public UserResponseDTO patchUser(Long id, UserUpdateDTO dto) {
        User user = findById(id);

        if (dto.getFirstName() != null || dto.getLastName() != null) {
            user.updateName(dto.getFirstName(), dto.getLastName());
        }

        if (dto.getAddress() != null)
            user.setAddress(dto.getAddress());
        if (dto.getEmail() != null)
            user.setEmail(dto.getEmail());
        if (dto.getPhone() != null)
            user.setPhone(dto.getPhone());
        if (dto.getRole() != null)
            user.setRole(dto.getRole());

        user.setUpdatedAt(LocalDateTime.now());

        auditEventPublisher.publish(
                "USER_UPDATED",
                toJson(Map.of(
                        "userId", String.valueOf(user.getId()))),
                "SUCCESS",
                null);

        return new UserResponseDTO(userRepository.save(user));
    }

    private String toJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Não foi possível serializar os dados do evento de auditoria.",
                    exception);
        }
    }

}