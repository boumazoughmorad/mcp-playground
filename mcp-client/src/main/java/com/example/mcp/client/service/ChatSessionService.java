package com.example.mcp.client.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * Manages interactive chat sessions, tool inspection, and Gemini API invocation.
 */
@Service
public class ChatSessionService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final ToolCallbackProvider toolCallbackProvider;
    private final String apiKey;
    private final String modelName;

    public ChatSessionService(
            ChatClient chatClient,
            ChatMemory chatMemory,
            ToolCallbackProvider toolCallbackProvider,
            @Value("${spring.ai.google.genai.api-key:not-configured}") String apiKey,
            @Value("${spring.ai.google.genai.chat.options.model:gemini-3.5-flash-lite}") String modelName) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.toolCallbackProvider = toolCallbackProvider;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    public boolean isApiKeyConfigured() {
        return apiKey != null && !apiKey.isBlank() && !"not-configured".equals(apiKey);
    }

    public String getModelName() {
        return modelName;
    }

    public List<ToolDescriptor> listDiscoveredTools() {
        ToolCallback[] callbacks = toolCallbackProvider.getToolCallbacks();
        return Arrays.stream(callbacks)
                .map(cb -> new ToolDescriptor(
                        cb.getToolDefinition().name(),
                        cb.getToolDefinition().description()))
                .toList();
    }

    public String sendMessage(String sessionId, String userMessage) {
        if (!isApiKeyConfigured()) {
            throw new IllegalStateException(
                    "GOOGLE_API_KEY is not configured. Set the GOOGLE_API_KEY environment variable and restart.");
        }
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("Message must not be empty.");
        }

        return chatClient.prompt()
                .user(userMessage)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, sessionId))
                .call()
                .content();
    }

    public void resetSession(String sessionId) {
        chatMemory.clear(sessionId);
    }

    public record ToolDescriptor(String name, String description) {
    }
}
