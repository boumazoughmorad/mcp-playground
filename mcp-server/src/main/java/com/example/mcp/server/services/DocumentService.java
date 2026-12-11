package com.example.mcp.server.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Local document repository service with strict path-traversal protection.
 *
 * <p>Security design:
 * <ul>
 *   <li>All file operations are sandboxed to {@link #baseDirectory}.</li>
 *   <li>Only regular {@code .md} and {@code .txt} files are accessible.</li>
 *   <li>Requested filenames are normalized and verified to remain inside {@code baseDirectory}
 *       (rejecting {@code ..}, absolute paths, drive letters, and symlinks pointing outside).</li>
 * </ul>
 * </p>
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".md", ".txt");

    private final Path baseDirectory;

    public DocumentService(@Value("${mcp.documents.dir:sample-documents}") String configuredDir) {
        this.baseDirectory = resolveBaseDirectory(configuredDir);
        log.info("DocumentService initialized with base directory: {}", this.baseDirectory);
    }

    /**
     * Resolves the documents directory cleanly whether the server is launched from
     * the repository root (mcp-playground/) or a submodule (mcp-client/ or mcp-server/).
     */
    private static Path resolveBaseDirectory(String configuredDir) {
        Path candidate = Path.of(configuredDir).toAbsolutePath().normalize();
        if (Files.isDirectory(candidate)) {
            return realPathOrNormalized(candidate);
        }
        // Fallback when launched from a child module directory (e.g., mcp-client/)
        Path parentCandidate = Path.of("..", configuredDir).toAbsolutePath().normalize();
        if (Files.isDirectory(parentCandidate)) {
            return realPathOrNormalized(parentCandidate);
        }
        return candidate;
    }

    private static Path realPathOrNormalized(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            return path.normalize();
        }
    }

    public Path getBaseDirectory() {
        return baseDirectory;
    }

    public record DocumentInfo(String filename, long sizeBytes, String extension) {
    }

    public record SearchMatch(String filename, int lineNumber, String lineSnippet) {
    }

    public List<DocumentInfo> listDocuments() throws IOException {
        if (!Files.isDirectory(baseDirectory)) {
            throw new IOException("Documents directory does not exist: " + baseDirectory);
        }

        try (Stream<Path> stream = Files.list(baseDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(this::hasAllowedExtension)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .map(this::toDocumentInfo)
                    .toList();
        }
    }

    public String readDocument(String filename) throws IOException {
        Path safePath = resolveSafeFile(filename);
        return Files.readString(safePath, StandardCharsets.UTF_8);
    }

    public List<SearchMatch> searchDocuments(String query) throws IOException {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be empty.");
        }
        if (!Files.isDirectory(baseDirectory)) {
            throw new IOException("Documents directory does not exist: " + baseDirectory);
        }

        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<SearchMatch> matches = new ArrayList<>();

        for (DocumentInfo doc : listDocuments()) {
            Path file = resolveSafeFile(doc.filename());
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.toLowerCase(Locale.ROOT).contains(needle)) {
                    matches.add(new SearchMatch(doc.filename(), i + 1, line.trim()));
                }
            }
        }
        return matches;
    }

    /**
     * Validates and resolves a filename strictly within {@link #baseDirectory}.
     */
    public Path resolveSafeFile(String filename) throws IOException {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Filename must not be empty.");
        }

        Path requested = Path.of(filename.trim());
        if (requested.isAbsolute()) {
            throw new SecurityException("Access denied: absolute paths are not permitted.");
        }

        Path resolved = baseDirectory.resolve(requested).normalize();
        if (!resolved.startsWith(baseDirectory)) {
            throw new SecurityException("Access denied: path traversal outside documents directory is forbidden.");
        }

        if (!Files.exists(resolved) || !Files.isRegularFile(resolved)) {
            throw new IOException("Document not found: " + filename);
        }

        // Verify real path (resolves symlinks) still resides inside baseDirectory
        Path realBase = realPathOrNormalized(baseDirectory);
        Path realTarget = resolved.toRealPath();
        if (!realTarget.startsWith(realBase)) {
            throw new SecurityException("Access denied: symlink escapes documents directory.");
        }

        if (!hasAllowedExtension(realTarget)) {
            throw new SecurityException("Access denied: only .md and .txt files may be read.");
        }

        return realTarget;
    }

    private boolean hasAllowedExtension(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.stream().anyMatch(name::endsWith);
    }

    private DocumentInfo toDocumentInfo(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String ext = (dot >= 0) ? name.substring(dot) : "";
        long size = 0L;
        try {
            size = Files.size(path);
        } catch (IOException ignored) {
            // Keep 0 if size cannot be read
        }
        return new DocumentInfo(name, size, ext);
    }
}
