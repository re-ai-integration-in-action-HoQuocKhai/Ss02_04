package com.example.hybridai.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatModel chatModel;

    // Tự động inject ChatModel tùy thuộc vào profile được active (Ollama hoặc OpenAI/OpenRouter)
    public ChatController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping
    public Map<String, String> chat(@RequestParam(defaultValue = "Xin chào, hãy giới thiệu ngắn về bạn!") String prompt) {
        String response = chatModel.call(prompt);
        return Map.of(
                "prompt", prompt,
                "response", response
        );
    }
}
