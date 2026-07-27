package br.com.loghub.api.service;

import br.com.loghub.api.client.N8nClient;
import br.com.loghub.api.dto.ChatRequestDTO;
import br.com.loghub.api.dto.ChatResponseDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    @Autowired
    private N8nClient n8nClient;

    public ChatResponseDTO process(ChatRequestDTO request) {
        return n8nClient.sendMessage(request);
    }
}
