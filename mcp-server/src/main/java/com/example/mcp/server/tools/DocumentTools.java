package com.example.mcp.server.tools;

import com.example.mcp.server.services.DocumentService;
import com.example.mcp.server.services.DocumentService.DocumentInfo;
import com.example.mcp.server.services.DocumentService.SearchMatch;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * Local Document Search & Filesystem MCP Tools.
 *
 * <h3>Teaching Guide (How this tool works in MCP + Gemini)</h3>
 * <ul>
 *   <li><b>What it does:</b> Safely lists, searches, and reads local {@code .md} and {@code .txt}
 *       files inside the configured {@code sample-documents} directory, with strict path-traversal
 *       protection.</li>
 *   <li><b>How it is registered:</b> Injected into {@code McpServerConfig} and wrapped by
 *       {@code MethodToolCallbackProvider}.</li>
 *   <li><b>How MCP exposes it:</b> Exposed as {@code list_documents}, {@code search_documents},
 *       and {@code read_document} in the MCP server's tool catalog.</li>
 *   <li><b>How the client discovers it:</b> Discovered via {@code tools/list} during MCP Client
 *       initialization.</li>
 *   <li><b>How Gemini decides to invoke it:</b> When asked about company policies, onboarding,
 *       technical docs, or local files, Gemini first lists or searches documents, then reads the
 *       relevant file(s) before answering.</li>
 *   <li><b>How the result is returned:</b> File metadata, matching lines, or full file content
 *       are returned as structured JSON responses over STDIO back to Gemini.</li>
 * </ul>
 */
@Component
public class DocumentTools {

    private final DocumentService documentService;

    public DocumentTools(DocumentService documentService) {
        this.documentService = documentService;
    }

    public record DocumentListResult(boolean success, String directory, List<DocumentInfo> documents, String error) {
    }

    public record DocumentSearchResult(boolean success, String query, int matchCount, List<SearchMatch> matches, String error) {
    }

    public record DocumentReadResult(boolean success, String filename, String content, String error) {
    }

    @Tool(name = "list_documents", description = "List all available Markdown (.md) and text (.txt) documents in the local documents directory.")
    public DocumentListResult listDocuments() {
        try {
            List<DocumentInfo> docs = documentService.listDocuments();
            return new DocumentListResult(true, documentService.getBaseDirectory().toString(), docs, null);
        } catch (IOException ex) {
            return new DocumentListResult(false, documentService.getBaseDirectory().toString(), List.of(), ex.getMessage());
        }
    }

    @Tool(name = "search_documents", description = "Search across all local documents for a keyword or phrase (case-insensitive) and return matching lines.")
    public DocumentSearchResult searchDocuments(
            @ToolParam(description = "Keyword or phrase to search for inside the documents") String query) {
        try {
            List<SearchMatch> matches = documentService.searchDocuments(query);
            return new DocumentSearchResult(true, query, matches.size(), matches, null);
        } catch (IllegalArgumentException | IOException ex) {
            return new DocumentSearchResult(false, query, 0, List.of(), ex.getMessage());
        }
    }

    @Tool(name = "read_document", description = "Read the full contents of a specific document by filename (e.g., company-information.md). Path traversal is blocked.")
    public DocumentReadResult readDocument(
            @ToolParam(description = "Name of the document file inside the documents directory") String filename) {
        try {
            String content = documentService.readDocument(filename);
            return new DocumentReadResult(true, filename, content, null);
        } catch (IllegalArgumentException | SecurityException | IOException ex) {
            return new DocumentReadResult(false, filename, null, ex.getMessage());
        }
    }
}
