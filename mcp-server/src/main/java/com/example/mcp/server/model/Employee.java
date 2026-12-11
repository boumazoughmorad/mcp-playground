package com.example.mcp.server.model;

/**
 * Immutable domain model representing an employee in the in-memory dataset.
 *
 * <p>Java records serialize cleanly to JSON via Jackson when returned from MCP tools,
 * giving the LLM structured, predictable fields to reason over.</p>
 */
public record Employee(
        int id,
        String name,
        String department,
        String role,
        double salary,
        String currency,
        String location,
        String hireDate
) {
}
