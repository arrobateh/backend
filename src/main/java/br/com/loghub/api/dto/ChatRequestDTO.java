package br.com.loghub.api.dto;

import br.com.loghub.api.enums.Role;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ChatRequestDTO(Role role, @JsonProperty("user_id") String userId, String message) {
}
