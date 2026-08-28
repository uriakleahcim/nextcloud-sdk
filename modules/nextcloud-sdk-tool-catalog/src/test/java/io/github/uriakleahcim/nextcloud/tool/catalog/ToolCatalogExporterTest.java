package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import io.github.uriakleahcim.nextcloud.core.id.ToolId;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;
import io.github.uriakleahcim.nextcloud.tool.api.ToolInputSchema;
import io.github.uriakleahcim.nextcloud.tool.api.ToolOutputSchema;
import io.github.uriakleahcim.nextcloud.tool.api.ToolParameter;
import io.github.uriakleahcim.nextcloud.tool.api.ToolSecurity;
import io.github.uriakleahcim.nextcloud.tool.api.ToolValueType;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolCatalogExporterTest {

    private ToolCatalog catalog;
    private ToolCatalogExporter exporter;

    @BeforeEach
    void setUp() {
        ToolDescriptor listFiles = new ToolDescriptor(
                new ToolId("nextcloud.files.list"),
                "nextcloud.files.list",
                "List files in a given directory path",
                new ToolInputSchema(List.of(
                        new ToolParameter("path", ToolValueType.STRING, true, "Target directory path", List.of(), "/", Map.of())
                ), false),
                ToolOutputSchema.object(),
                new ToolSecurity(Set.of("files.read"), false),
                Map.of()
        );

        ToolDescriptor deleteFile = new ToolDescriptor(
                new ToolId("nextcloud.files.delete"),
                "nextcloud.files.delete",
                "Delete a file or folder permanently",
                new ToolInputSchema(List.of(
                        new ToolParameter("path", ToolValueType.STRING, true, "Path to delete", List.of(), null, Map.of())
                ), false),
                ToolOutputSchema.object(),
                new ToolSecurity(Set.of("files.write"), true),
                Map.of()
        );

        catalog = new ToolCatalogBuilder()
                .name("Nextcloud MCP Tool Catalog")
                .version("1.0.0")
                .addAll(List.of(listFiles, deleteFile))
                .build();

        exporter = new ToolCatalogExporter();
    }

    @Test
    void exportJson() throws IOException {
        String json = exporter.exportJson(catalog);
        assertNotNull(json);
        assertTrue(json.contains("\"name\" : \"Nextcloud MCP Tool Catalog\""));
        assertTrue(json.contains("\"nextcloud.files.list\""));
        assertTrue(json.contains("\"nextcloud.files.delete\""));
        assertTrue(json.contains("\"totalTools\" : 2"));
    }

    @Test
    void exportMcpJson() throws IOException {
        String mcpJson = exporter.exportMcpJson(catalog);
        assertNotNull(mcpJson);
        assertTrue(mcpJson.contains("\"tools\" : ["));
        assertTrue(mcpJson.contains("\"name\" : \"nextcloud.files.list\""));
        assertTrue(mcpJson.contains("\"inputSchema\" : {"));
        assertTrue(mcpJson.contains("\"path\" : {"));
    }

    @Test
    void exportMarkdown() {
        String markdown = exporter.exportMarkdown(catalog);
        assertNotNull(markdown);
        assertTrue(markdown.contains("# Nextcloud MCP Tool Catalog"));
        assertTrue(markdown.contains("## Categories"));
        assertTrue(markdown.contains("## Files"));
        assertTrue(markdown.contains("### `nextcloud.files.delete`"));
        assertTrue(markdown.contains("- **Destructive:** Yes"));
        assertTrue(markdown.contains("- **Required Scopes:** `files.write`"));
        assertTrue(markdown.contains("| `path` | `string` | **Yes** | Path to delete |"));
    }

    @Test
    void exportViaEnum() throws IOException {
        String json = exporter.export(catalog, ExportFormat.JSON);
        String mcp = exporter.export(catalog, ExportFormat.MCP_JSON);
        String md = exporter.export(catalog, ExportFormat.MARKDOWN);

        assertNotNull(json);
        assertNotNull(mcp);
        assertNotNull(md);
    }
}