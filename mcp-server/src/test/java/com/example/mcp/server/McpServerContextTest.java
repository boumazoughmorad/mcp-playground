package com.example.mcp.server;

import com.example.mcp.server.config.McpServerConfig;
import com.example.mcp.server.services.DocumentService;
import com.example.mcp.server.services.EmployeeService;
import com.example.mcp.server.tools.CalculatorTools;
import com.example.mcp.server.tools.DateTimeTools;
import com.example.mcp.server.tools.DocumentTools;
import com.example.mcp.server.tools.EmployeeTools;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {
        McpServerConfig.class,
        CalculatorTools.class,
        EmployeeTools.class,
        DateTimeTools.class,
        DocumentTools.class,
        EmployeeService.class,
        DocumentService.class
})
class McpServerContextTest {

    @Autowired
    private ToolCallbackProvider toolCallbackProvider;

    @Test
    void shouldRegisterAllFifteenMcpTools() {
        ToolCallback[] callbacks = toolCallbackProvider.getToolCallbacks();
        Set<String> toolNames = Arrays.stream(callbacks)
                .map(cb -> cb.getToolDefinition().name())
                .collect(Collectors.toSet());

        assertTrue(toolNames.containsAll(Set.of(
                "add", "subtract", "multiply", "divide",
                "get_all_employees", "get_employee_by_id", "search_employees",
                "get_employees_by_department", "get_average_salary",
                "get_current_date", "get_current_time", "calculate_days_between",
                "list_documents", "search_documents", "read_document"
        )), "Missing expected MCP tools. Found: " + toolNames);
        assertEquals(15, toolNames.size());
    }
}
