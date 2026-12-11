package com.example.mcp.client;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the MCP Client + Google Gemini Interactive CLI Application.
 *
 * <p>In MCP terminology, this application acts as both the <b>MCP Host</b> (orchestrating
 * Gemini and the user conversation) and the <b>MCP Client</b> (spawning and communicating
 * with the local {@code mcp-server} process over STDIO).</p>
 */
@SpringBootApplication
public class McpClientApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpClientApplication.class, args);
    }
}
