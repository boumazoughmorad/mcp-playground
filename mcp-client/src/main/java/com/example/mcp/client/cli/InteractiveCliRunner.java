package com.example.mcp.client.cli;

import com.example.mcp.client.service.ChatSessionService;
import com.example.mcp.client.service.ChatSessionService.ToolDescriptor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Scanner;
import java.util.UUID;

/**
 * Interactive terminal chatbot for the MCP Learning Playground.
 *
 * <p>Supports multi-turn conversation sessions, tool inspection ({@code tools}),
 * session reset ({@code clear}), and graceful exit ({@code exit} or {@code quit}).</p>
 */
@Component
@ConditionalOnProperty(name = "mcp.cli.enabled", havingValue = "true", matchIfMissing = true)
public class InteractiveCliRunner implements CommandLineRunner {

    private final ChatSessionService chatSessionService;
    private final ConfigurableApplicationContext applicationContext;

    public InteractiveCliRunner(
            ChatSessionService chatSessionService,
            ConfigurableApplicationContext applicationContext) {
        this.chatSessionService = chatSessionService;
        this.applicationContext = applicationContext;
    }

    @Override
    public void run(String... args) {
        String sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);
        List<ToolDescriptor> tools = chatSessionService.listDiscoveredTools();

        printBanner(sessionId, tools.size());

        if (!chatSessionService.isApiKeyConfigured()) {
            System.out.println("[WARN] GOOGLE_API_KEY is not set! You can still inspect 'tools', "
                    + "but chatting with Gemini requires GOOGLE_API_KEY.");
            System.out.println();
        }

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("USER: ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine().trim();
                if (input.isEmpty()) {
                    continue;
                }

                if ("exit".equalsIgnoreCase(input) || "quit".equalsIgnoreCase(input)) {
                    System.out.println("Goodbye! Closing MCP session " + sessionId + ".");
                    break;
                }

                if ("help".equalsIgnoreCase(input)) {
                    printHelp();
                    continue;
                }

                if ("tools".equalsIgnoreCase(input)) {
                    printTools(chatSessionService.listDiscoveredTools());
                    continue;
                }

                if ("clear".equalsIgnoreCase(input)) {
                    chatSessionService.resetSession(sessionId);
                    sessionId = "session-" + UUID.randomUUID().toString().substring(0, 8);
                    System.out.println("[Session cleared. Started new session: " + sessionId + "]\n");
                    continue;
                }

                try {
                    String response = chatSessionService.sendMessage(sessionId, input);
                    System.out.println("\nASSISTANT:\n" + response + "\n");
                } catch (Exception ex) {
                    System.out.println("\n[ERROR] " + ex.getMessage() + "\n");
                }
            }
        }
        int exitCode = SpringApplication.exit(applicationContext, () -> 0);
        System.exit(exitCode);
    }

    private void printBanner(String sessionId, int toolCount) {
        System.out.println("==================================================================");
        System.out.println("  Spring AI + Google Gemini + MCP Learning Playground");
        System.out.println("==================================================================");
        System.out.println("  Model            : " + chatSessionService.getModelName());
        System.out.println("  Session ID       : " + sessionId);
        System.out.println("  MCP Tools Loaded : " + toolCount);
        System.out.println("  Commands         : tools | clear | help | exit | quit");
        System.out.println("==================================================================\n");
    }

    private void printHelp() {
        System.out.println("""
                Available commands:
                  tools  - List all MCP tools discovered from the connected MCP server
                  clear  - Clear conversation memory and start a fresh session
                  help   - Show this help message
                  exit   - Exit the application (or type 'quit')

                Example prompts to try:
                  - Calculate the average salary of employees in Engineering.
                  - Who works in Engineering and what is 15000 * 12?
                  - What is today's date and how many days until 2026-12-20?
                  - Search the local documents for 'hackathon' and summarize what you find.
                """);
    }

    private void printTools(List<ToolDescriptor> tools) {
        System.out.println("\nDiscovered MCP Tools (" + tools.size() + "):");
        for (int i = 0; i < tools.size(); i++) {
            ToolDescriptor tool = tools.get(i);
            System.out.printf("  %2d. %-28s - %s%n", i + 1, tool.name(), tool.description());
        }
        System.out.println();
    }
}
