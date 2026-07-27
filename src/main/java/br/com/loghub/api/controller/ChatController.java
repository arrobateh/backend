package br.com.loghub.api.controller;

import br.com.loghub.api.dto.ChatMessageRequestDTO;
import br.com.loghub.api.dto.ChatRequestDTO;
import br.com.loghub.api.dto.ChatResponseDTO;
import br.com.loghub.api.entity.User;
import br.com.loghub.api.repository.UserRepository;
import br.com.loghub.api.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/chat")
@Tag(name = "Chat", description = "Endpoints for chatbot interaction")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Send message to chat", description = "Sends a message to the chatbot and returns its response")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Chat response generated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid chat request"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ChatResponseDTO> chat(@RequestBody ChatMessageRequestDTO body) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não encontrado."));

        ChatRequestDTO request = new ChatRequestDTO(
                user.getRole(),
                String.valueOf(user.getId()),
                body.message()
        );
        return ResponseEntity.ok(chatService.process(request));
    }
}
