package com.example.mcp.client;

import com.example.mcp.client.service.ChatSessionService;
import com.example.mcp.client.service.ChatSessionService.ToolDescriptor;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Local end-to-end integration tests verifying MCP Server startup, STDIO transport,
 * JSON-RPC tool discovery, and actual tool execution WITHOUT requiring a Gemini API key.
 */
@SpringBootTest(properties = {
        "mcp.cli.enabled=false",
        "spring.ai.mcp.client.stdio.servers-configuration=classpath:mcp-servers-config.json"
})
class McpStdioIntegrationTest {

    @Autowired
    private ChatSessionService chatSessionService;

    @Autowired
    private List<McpSyncClient> mcpSyncClients;

    @Test
    void springAiMcpClientShouldDiscoverAllFifteenTools() {
        List<ToolDescriptor> tools = chatSessionService.listDiscoveredTools();
        Set<String> names = tools.stream().map(ToolDescriptor::name).collect(Collectors.toSet());

        assertTrue(names.containsAll(Set.of(
                "add", "subtract", "multiply", "divide",
                "get_all_employees", "get_employee_by_id", "search_employees",
                "get_employees_by_department", "get_average_salary",
                "get_current_date", "get_current_time", "calculate_days_between",
                "list_documents", "search_documents", "read_document"
        )), "Expected all 15 MCP tools to be discovered via Spring AI MCP Client, found: " + names);
    }

    @Test
    void mcpSyncClientShouldExecuteToolsOverStdio() {
        assertFalse(mcpSyncClients.isEmpty(), "Expected at least one connected McpSyncClient");
        McpSyncClient client = mcpSyncClients.get(0);

        ListToolsResult toolsResult = client.listTools();
        assertEquals(15, toolsResult.tools().size());

        // 1. Calculator: add(10, 32) -> 42
        CallToolResult addResult = client.callTool(new CallToolRequest("add", Map.of("a", 10, "b", 32)));
        String addText = extractText(addResult);
        assertTrue(addText.contains("42"), "Expected 42 in add result: " + addText);

        // 2. Calculator: divide(10, 0) -> division by zero error
        CallToolResult divZeroResult = client.callTool(new CallToolRequest("divide", Map.of("a", 10, "b", 0)));
        String divZeroText = extractText(divZeroResult);
        assertTrue(divZeroText.toLowerCase().contains("zero"), "Expected division by zero message: " + divZeroText);

        // 3. Employee: get_average_salary("Engineering") -> 12500.0 MAD
        CallToolResult avgResult = client.callTool(new CallToolRequest("get_average_salary", Map.of("department", "Engineering")));
        String avgText = extractText(avgResult);
        assertTrue(avgText.contains("12500"), "Expected 12500 in average salary result: " + avgText);

        // 4. DateTime: calculate_days_between
        CallToolResult daysResult = client.callTool(new CallToolRequest(
                "calculate_days_between",
                Map.of("startDate", "2026-01-01", "endDate", "2026-01-11")));
        String daysText = extractText(daysResult);
        assertTrue(daysText.contains("10"), "Expected 10 days in result: " + daysText);

        // 5. Documents: search_documents & path traversal protection
        CallToolResult searchResult = client.callTool(new CallToolRequest("search_documents", Map.of("query", "hackathon")));
        assertTrue(extractText(searchResult).contains("company-information.md"));

        CallToolResult traversalResult = client.callTool(new CallToolRequest("read_document", Map.of("filename", "../pom.xml")));
        String traversalText = extractText(traversalResult).toLowerCase();
        assertTrue(traversalText.contains("denied") || traversalText.contains("traversal"),
                "Expected path traversal rejection: " + traversalText);
    }

    private static String extractText(CallToolResult result) {
        return result.content().stream()
                .filter(TextContent.class::isInstance)
                .map(TextContent.class::cast)
                .map(TextContent::text)
                .collect(Collectors.joining("\n"));
    }
}
