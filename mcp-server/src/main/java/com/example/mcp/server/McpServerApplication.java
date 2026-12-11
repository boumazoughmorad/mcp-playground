package com.example.mcp.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the local MCP Server.
 *
 * <p>When started by the MCP Client (or directly for debugging), this Spring Boot
 * application runs without an HTTP web server and communicates over
 * standard input (STDIN) and standard output (STDOUT) using JSON-RPC 2.0.</p>
 */
@SpringBootApplication
public class McpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpServerApplication.class, args);
    }
}
