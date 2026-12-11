package com.example.mcp.server.tools;

import com.example.mcp.server.services.DocumentService;
import com.example.mcp.server.tools.DocumentTools.DocumentListResult;
import com.example.mcp.server.tools.DocumentTools.DocumentReadResult;
import com.example.mcp.server.tools.DocumentTools.DocumentSearchResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentToolsTest {

    private final DocumentTools documentTools = new DocumentTools(new DocumentService("sample-documents"));

    @Test
    void shouldListSearchAndReadDocuments() {
        DocumentListResult list = documentTools.listDocuments();
        assertTrue(list.success(), "Expected listDocuments to succeed: " + list.error());
        assertTrue(list.documents().size() >= 3);

        DocumentSearchResult search = documentTools.searchDocuments("hackathon");
        assertTrue(search.success());
        assertTrue(search.matchCount() >= 1);

        DocumentReadResult read = documentTools.readDocument("company-information.md");
        assertTrue(read.success());
        assertTrue(read.content().contains("AtlasTech Morocco"));
    }

    @Test
    void shouldBlockPathTraversalAttempts() {
        DocumentReadResult traversal = documentTools.readDocument("../pom.xml");
        assertFalse(traversal.success());
        assertNotNull(traversal.error());
        assertTrue(traversal.error().toLowerCase().contains("traversal")
                || traversal.error().toLowerCase().contains("denied"));

        DocumentReadResult absolute = documentTools.readDocument("C:\\Windows\\win.ini");
        assertFalse(absolute.success());
        assertNotNull(absolute.error());
    }
}
