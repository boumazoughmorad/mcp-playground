package com.example.mcp.client;

import com.example.mcp.client.service.ChatSessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Live end-to-end integration test exercising Google Gemini -> Spring AI ChatClient ->
 * MCP Client -> STDIO -> local MCP Server.
 *
 * <p>Runs automatically when the {@code GOOGLE_API_KEY} environment variable is set.</p>
 */
@SpringBootTest(properties = {"mcp.cli.enabled=false"})
@EnabledIfEnvironmentVariable(named = "GOOGLE_API_KEY", matches = ".+")
class GeminiMcpLiveIntegrationTest {

    @Autowired
    private ChatSessionService chatSessionService;

    @Test
    void geminiShouldInvokeEmployeeToolsForAverageSalary() {
        String response = chatSessionService.sendMessage(
                "live-test-1",
                "Calculate the average salary of employees in Engineering.");
        assertNotNull(response);
        assertTrue(response.contains("12,500") || response.contains("12500"),
                "Expected Engineering average salary (12,500 MAD) in Gemini response: " + response);
    }

    @Test
    void geminiShouldInvokeMultipleToolsInOneTurn() {
        String response = chatSessionService.sendMessage(
                "live-test-2",
                "What is 25 multiplied by 4, and how many days are between 2026-01-01 and 2026-01-15?");
        assertNotNull(response);
        assertTrue(response.contains("100"), "Expected 100 in Gemini response: " + response);
        assertTrue(response.contains("14"), "Expected 14 in Gemini response: " + response);
    }
}
