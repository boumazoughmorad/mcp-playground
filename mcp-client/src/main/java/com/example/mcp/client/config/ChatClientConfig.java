package com.example.mcp.client.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures Spring AI's {@link ChatClient} with:
 * <ol>
 *   <li>A clear system prompt instructing Gemini to rely on discovered MCP tools.</li>
 *   <li>In-memory conversation history via {@link MessageChatMemoryAdvisor}.</li>
 *   <li>All MCP tools discovered from the connected STDIO MCP Server(s) via
 *       {@link ToolCallbackProvider}.</li>
 * </ol>
 */
@Configuration
public class ChatClientConfig {

    private static final String SYSTEM_PROMPT = """
            You are an intelligent, helpful Agentic AI Assistant running in a Spring AI + MCP learning playground.
            You have access to local tools exposed by an MCP Server over STDIO:
            - Calculator tools (add, subtract, multiply, divide)
            - Employee management tools (get_all_employees, get_employee_by_id, search_employees, get_employees_by_department, get_average_salary)
            - Date and time tools (get_current_date, get_current_time, calculate_days_between)
            - Local document search tools (list_documents, search_documents, read_document)

            Rules:
            1. Always use the appropriate MCP tools for math, employee data, dates/times, and local documents instead of guessing.
            2. You may invoke multiple tools in sequence or in parallel to answer complex requests.
            3. Present tool results clearly, accurately, and concisely. Include units (such as MAD for salaries) when relevant.
            4. If a tool returns an error (such as division by zero or file not found), explain the error clearly to the user.
            """;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
    }

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory,
            ToolCallbackProvider mcpToolCallbackProvider) {

        return chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(mcpToolCallbackProvider.getToolCallbacks())
                .build();
    }
}
