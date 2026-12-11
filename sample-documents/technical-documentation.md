# Technical Documentation: MCP & Spring AI Architecture

## 1. Model Context Protocol (MCP)

MCP is an open protocol that standardizes how LLM applications (Hosts/Clients) discover and invoke external tools, resources, and prompts exposed by MCP Servers.

### Key Concepts

- **JSON-RPC 2.0**: Every request, response, and notification between Client and Server is a single-line JSON-RPC 2.0 message.
- **STDIO Transport**: The MCP Client spawns the MCP Server as a child process.
  - Client writes JSON-RPC requests to the server's **STDIN**.
  - Server writes JSON-RPC responses to its **STDOUT**.
  - Server writes diagnostic logs ONLY to **STDERR** (never STDOUT, which would corrupt JSON-RPC framing).

## 2. Tool Discovery Lifecycle

1. Client sends `initialize` handshake.
2. Server responds with capabilities (`tools`, `resources`, `prompts`).
3. Client sends `tools/list`.
4. Server returns JSON Schema definitions for every registered `@Tool` / `@McpTool`.
5. Spring AI wraps each MCP tool into a `ToolCallback` and passes it to Gemini.
6. When Gemini decides to call a tool, Spring AI routes the call through `McpSyncClient` -> STDIO -> MCP Server -> Java method -> result back to Gemini.
