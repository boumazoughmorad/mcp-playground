# MCP Learning Playground: Spring AI + Google Gemini + Java 21

A complete, runnable **Model Context Protocol (MCP)** learning playground built with **Java 21**, **Spring Boot 4.0**, **Spring AI 2.0**, **Google Gemini**, and the **MCP Java SDK** using **STDIO transport**.

This repository is designed for **Agentic AI Engineering** learners who want to understand *every layer* of how an LLM discovers, selects, invokes, and reasons over local tools—without needing Anthropic, Brave Search, or any paid external tool APIs.

---

## Architecture Overview

```mermaid
flowchart TB
    User["User (Interactive Terminal CLI)"]
    Host["MCP Host: Spring Boot CLI (mcp-client)"]
    ChatClient["Spring AI ChatClient + ChatMemory"]
    Gemini["Google Gemini API (gemini-3.5-flash-lite)"]
    McpClient["Spring AI MCP Client (McpSyncClient)"]
    Stdio["STDIO Transport (STDIN / STDOUT JSON-RPC 2.0 | STDERR Logs)"]
    McpServer["Local MCP Server (mcp-server JAR)"]

    User -->|"Prompt"| Host
    Host --> ChatClient
    ChatClient <-->|"Prompt + Tool Schemas / Function Calls"| Gemini
    ChatClient <-->|"ToolCallbackProvider"| McpClient
    McpClient <-->|"JSON-RPC 2.0 over Pipes"| Stdio
    Stdio <--> McpServer

    subgraph Tools["Local MCP Server Tools (15 Tools)"]
        Calc["Calculator Tools (4)"]
        Emp["Employee Tools (5)"]
        Date["Date & Time Tools (3)"]
        Docs["Document Search Tools (3)"]
    end

    McpServer --- Tools
```

---

## Project Structure

```text
mcp-playground/
├── pom.xml                          # Multi-module parent POM (Spring Boot 4.0.0, Spring AI 2.0.0, Java 21)
├── mvnw / mvnw.cmd                  # Maven Wrapper (no global mvn installation required)
├── .env.example                     # Environment variable template (GOOGLE_API_KEY)
├── .gitignore
├── README.md
├── sample-documents/                # Local sandboxed documents for Document Search Tools
│   ├── employees.md
│   ├── company-information.md
│   ├── technical-documentation.md
│   └── onboarding-guide.txt
├── mcp-server/                      # Standalone STDIO MCP Server module
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/mcp/server/
│       │   ├── McpServerApplication.java
│       │   ├── config/McpServerConfig.java
│       │   ├── model/Employee.java
│       │   ├── services/{EmployeeService,DocumentService}.java
│       │   └── tools/{CalculatorTools,EmployeeTools,DateTimeTools,DocumentTools}.java
│       └── resources/
│           ├── application.properties
│           └── logback-spring.xml   # Routes ALL logs to STDERR so STDOUT stays clean
└── mcp-client/                      # Spring Boot Interactive CLI + Gemini + MCP Client
    ├── pom.xml
    └── src/main/
        ├── java/com/example/mcp/client/
        │   ├── McpClientApplication.java
        │   ├── cli/InteractiveCliRunner.java
        │   ├── config/ChatClientConfig.java
        │   └── service/ChatSessionService.java
        └── resources/
            ├── application.properties
            └── mcp-servers-config.json
```

---

## Quick Start (Windows PowerShell & Git Bash)

### Prerequisites

- **Java 21+** installed (verify with `java -version`).
- **Google Gemini API Key** from [Google AI Studio](https://aistudio.google.com/apikey) (free tier available; no credit card required).

### 1. Build & Run Tests

**Windows PowerShell:**
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.2"   # Adjust to your JDK 21+ path if JAVA_HOME is not set
.\mvnw.cmd clean package
```

**Git Bash:**
```bash
export JAVA_HOME="/c/Program Files/Java/jdk-25.0.2"   # Adjust to your JDK 21+ path if JAVA_HOME is not set
./mvnw clean package
```

> **Note:** `mcp-client` integration tests automatically spawn `mcp-server/target/mcp-server-1.0.0-SNAPSHOT.jar` over STDIO and verify all 15 tools without requiring `GOOGLE_API_KEY`.

### 2. Run the Interactive CLI with Google Gemini

Run from the **repository root** (`mcp-playground/`):

**Windows PowerShell:**
```powershell
$env:GOOGLE_API_KEY = "your-google-gemini-api-key"
java -jar mcp-client\target\mcp-client-1.0.0-SNAPSHOT.jar
```

**Git Bash:**
```bash
export GOOGLE_API_KEY="your-google-gemini-api-key"
java -jar mcp-client/target/mcp-client-1.0.0-SNAPSHOT.jar
```

### 3. Example Prompts to Try

```text
USER: Calculate the average salary of employees in Engineering.
USER: Who works in Engineering and what is 15000 * 12?
USER: What is today's date and how many days until 2026-12-20?
USER: Search the local documents for 'hackathon' and summarize what you find.
USER: tools
USER: clear
USER: exit
```

---

## Deep-Dive MCP Architecture Guide

### 1. What is MCP?

The **Model Context Protocol (MCP)** is an open standard that defines a uniform way for AI applications to connect to external data sources and executable tools. Think of MCP as **"USB-C for AI applications"**: any MCP-compatible client can talk to any MCP-compatible server using the same protocol.

### 2. Why MCP Exists

Before MCP, connecting $M$ AI applications (IDEs, chatbots, agents) to $N$ tools/data sources (databases, filesystems, internal APIs) required writing $M \times N$ custom integrations. MCP turns this into an $M + N$ problem: build one MCP Server for a capability, and any MCP Client (Spring AI, Claude Desktop, Cursor, etc.) can use it immediately.

### 3. MCP Host vs. MCP Client vs. MCP Server

| Role | In This Project | Responsibility |
| :--- | :--- | :--- |
| **MCP Host** | `mcp-client` (`McpClientApplication`, `ChatClient`) | User-facing application that manages the LLM (`Gemini`), conversation memory, and security policies. |
| **MCP Client** | `spring-ai-starter-mcp-client` (`McpSyncClient`) | Protocol engine inside the Host that maintains a 1:1 connection with an MCP Server, handles handshakes, and translates tool calls. |
| **MCP Server** | `mcp-server` (`McpServerApplication`) | Standalone process that exposes capabilities (`tools`, `resources`, `prompts`) over STDIO or HTTP/SSE. |

### 4. How JSON-RPC 2.0 Communication Works

Every message exchanged between `mcp-client` and `mcp-server` is a newline-delimited **JSON-RPC 2.0** object:

1. **Handshake (`initialize`)**:
   ```json
   {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"mcp-playground-client","version":"1.0.0"}}}
   ```
2. **Tool Discovery (`tools/list`)**:
   ```json
   {"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}
   ```
3. **Tool Invocation (`tools/call`)**:
   ```json
   {"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"get_average_salary","arguments":{"department":"Engineering"}}}
   ```

### 5. What STDIO Transport Means

With **STDIO transport**, the MCP Client spawns the MCP Server as a **child OS process**:
- **STDIN** (Client -> Server): Carries JSON-RPC requests.
- **STDOUT** (Server -> Client): Carries JSON-RPC responses **only**.
- **STDERR** (Server -> Console/Logs): Carries diagnostic logs.

> **Golden Rule:** Never print `System.out.println(...)`, Spring Boot ASCII banners (`spring.main.banner-mode=off`), or Logback `System.out` logs in a STDIO MCP Server! Any non-JSON text on STDOUT corrupts the JSON-RPC stream. Look at `mcp-server/src/main/resources/logback-spring.xml` to see `<target>System.err</target>`.

### 6. How Tools Are Discovered

1. In `mcp-server`, methods annotated with `@Tool` and `@ToolParam` are registered into `MethodToolCallbackProvider` (`McpServerConfig.java`).
2. `spring-ai-starter-mcp-server` converts each method into an MCP tool definition with a **JSON Schema** for its parameters.
3. On startup, `mcp-client` launches the server defined in `mcp-servers-config.json` and calls `tools/list`.
4. `spring-ai-starter-mcp-client` wraps every discovered MCP tool into a Spring AI `ToolCallback` and injects `ToolCallbackProvider` into `ChatClient`.

### 7. How Gemini Decides to Call Tools

When you send a prompt to `ChatClient`, Spring AI attaches the JSON Schemas of all 15 discovered MCP tools to the Gemini API request. Gemini's reasoning engine compares your question against the tool names and descriptions:
- If the answer is conversational, Gemini replies directly.
- If the question requires live math, employee data, dates, or local files, Gemini emits a structured **Function Call** (e.g., `get_average_salary(department="Engineering")`).

### 8. How Tool Execution Works Step by Step

```mermaid
sequenceDiagram
    participant U as User
    participant C as Spring AI ChatClient
    participant G as Google Gemini
    participant M as MCP Client
    participant S as MCP Server (STDIO)

    U->>C: "Average salary in Engineering?"
    C->>G: Prompt + 15 Tool Schemas
    G-->>C: FunctionCall: get_average_salary(department="Engineering")
    C->>M: Invoke ToolCallback
    M->>S: STDIN: JSON-RPC tools/call
    S-->>M: STDOUT: {"averageSalary":12500.0,"currency":"MAD",...}
    M-->>C: Tool Observation (JSON)
    C->>G: Prompt + Tool Observation
    G-->>C: "The average salary in Engineering is 12,500 MAD."
    C-->>U: Display final answer
```

### 9. How the Result Returns to Gemini

1. `mcp-server` executes the Java method and Jackson serializes the returned record/list to JSON.
2. `mcp-client` reads the JSON-RPC response from the server's STDOUT.
3. Spring AI attaches that JSON payload as a **tool response message** in the conversation and automatically performs a second call to Gemini.
4. Gemini reads the verified data and writes a natural-language response (or issues additional tool calls if more data is needed).

### 10. How to Add a New MCP Tool

1. Create a new `@Component` in `mcp-server/src/main/java/com/example/mcp/server/tools/` (or add a method to an existing tool class).
2. Annotate the method with `@Tool(name = "...", description = "...")` and parameters with `@ToolParam(description = "...")`.
3. If you created a new class, inject it into `McpServerConfig.playgroundToolCallbackProvider(...)` and pass it to `.toolObjects(...)`.
4. Rebuild (`.\mvnw.cmd clean package`) and restart `mcp-client`—Gemini discovers the new tool automatically!

### 11. How to Connect Another MCP Server

Add another entry under `"mcpServers"` in `mcp-client/src/main/resources/mcp-servers-config.json`.

For example, to add a Node.js-based MCP server on **Windows** (note the required `cmd.exe /c` wrapper):
```json
{
  "mcpServers": {
    "mcp-playground-server": {
      "command": "java",
      "args": ["-jar", "mcp-server/target/mcp-server-1.0.0-SNAPSHOT.jar"],
      "env": {
        "MCP_DOCUMENTS_DIR": "sample-documents"
      }
    },
    "another-npx-server": {
      "command": "cmd.exe",
      "args": ["/c", "npx", "-y", "@example/some-mcp-server"]
    }
  }
}
```

### 12. How to Debug MCP Communication

- **Test the server standalone** by piping JSON-RPC into STDIN (logs appear on STDERR):
  ```powershell
  '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"manual","version":"1.0"}}}' | java -jar mcp-server\target\mcp-server-1.0.0-SNAPSHOT.jar
  ```
- **Inspect discovered tools** in the interactive CLI by typing `tools`.
- **Increase client logging** in `mcp-client/src/main/resources/application.properties` (`logging.level.io.modelcontextprotocol=DEBUG` or `logging.level.org.springframework.ai=DEBUG`).
- **Run local integration tests** (`McpStdioIntegrationTest`) to verify STDIO framing without calling Gemini.

---

## Practical Learning Roadmap (Progressively Harder Exercises)

1. **Level 1 — Add a New Tool:** Add `power(base, exponent)` and `percentage(value, total)` to `CalculatorTools.java`, write unit tests, rebuild, and ask Gemini to compute salary percentages.
2. **Level 2 — Add Rich Filtering:** Add `get_employees_hired_after(date)` to `EmployeeTools.java` using `java.time.LocalDate` and test multi-tool chaining (e.g., *"Who was hired after 2023-01-01 and what is their average salary?"*).
3. **Level 3 — Expose an MCP Resource:** Read Spring AI MCP Server documentation on `@McpResource` / `SyncResourceSpecification` and expose `company-information.md` as a read-only MCP Resource (`file://company-information`).
4. **Level 4 — Expose an MCP Prompt Template:** Add a reusable MCP Prompt (e.g., `onboarding-summary`) on the server and fetch it from `McpSyncClient`.
5. **Level 5 — Multi-Server Architecture:** Split `DocumentTools` into its own separate `mcp-docs-server` module, register both servers in `mcp-servers-config.json`, and watch Gemini seamlessly orchestrate tools across two independent processes!
6. **Level 6 — Streamable HTTP / SSE Transport:** Add a WebMVC/WebFlux MCP Server profile so remote clients can connect over HTTP in addition to local STDIO.
