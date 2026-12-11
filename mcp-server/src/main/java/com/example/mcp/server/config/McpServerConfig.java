package com.example.mcp.server.config;

import com.example.mcp.server.tools.CalculatorTools;
import com.example.mcp.server.tools.DateTimeTools;
import com.example.mcp.server.tools.DocumentTools;
import com.example.mcp.server.tools.EmployeeTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Central MCP Server Tool Registration Configuration.
 *
 * <p><b>How tool registration works in Spring AI MCP Server:</b></p>
 * <ol>
 *   <li>Each tool class ({@link CalculatorTools}, {@link EmployeeTools}, {@link DateTimeTools},
 *       {@link DocumentTools}) is a standard Spring {@code @Component} with {@code @Tool} methods.</li>
 *   <li>{@link MethodToolCallbackProvider} uses reflection to inspect all {@code @Tool} and
 *       {@code @ToolParam} annotations on those beans and builds {@code ToolCallback} descriptors
 *       with JSON Schemas.</li>
 *   <li>Spring AI's {@code spring-ai-starter-mcp-server} auto-configuration picks up every
 *       {@link ToolCallbackProvider} bean in the Spring context and automatically exposes its
 *       tools over the MCP STDIO transport.</li>
 * </ol>
 */
@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider playgroundToolCallbackProvider(
            CalculatorTools calculatorTools,
            EmployeeTools employeeTools,
            DateTimeTools dateTimeTools,
            DocumentTools documentTools) {

        return MethodToolCallbackProvider.builder()
                .toolObjects(calculatorTools, employeeTools, dateTimeTools, documentTools)
                .build();
    }
}
