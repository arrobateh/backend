package br.com.loghub.api.client;

import br.com.loghub.api.dto.ChatRequestDTO;
import br.com.loghub.api.dto.ChatResponseDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class N8nClient {
    private final RestClient restClient;

    public N8nClient(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    @Value("${n8n.webhook.url}")
    private String webhookUrl;

    public ChatResponseDTO sendMessage(ChatRequestDTO request) {
        return restClient.post()
                .uri(webhookUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(ChatResponseDTO.class);
    }
}
