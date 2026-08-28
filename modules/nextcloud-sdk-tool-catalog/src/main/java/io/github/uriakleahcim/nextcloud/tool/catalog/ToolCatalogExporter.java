package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class ToolCatalogExporter {
    private final ToolCatalogJsonWriter jsonWriter;

    public ToolCatalogExporter() {
        this(new ToolCatalogJsonWriter());
    }

    public ToolCatalogExporter(ToolCatalogJsonWriter jsonWriter) {
        this.jsonWriter = Preconditions.requireNonNull(jsonWriter, "jsonWriter");
    }

    public String export(ToolCatalog catalog, ExportFormat format) throws IOException {
        Preconditions.requireNonNull(catalog, "catalog");
        Preconditions.requireNonNull(format, "format");
        return switch (format) {
            case JSON -> exportJson(catalog);
            case MCP_JSON -> exportMcpJson(catalog);
            case MARKDOWN -> exportMarkdown(catalog);
        };
    }

    public String exportJson(ToolCatalog catalog) throws IOException {
        return jsonWriter.writeCatalog(catalog);
    }

    public String exportMcpJson(ToolCatalog catalog) throws IOException {
        return jsonWriter.writeMcpTools(catalog);
    }

    public String exportMarkdown(ToolCatalog catalog) {
        Preconditions.requireNonNull(catalog, "catalog");
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(catalog.name()).append("\n\n");
        sb.append("**Version:** ").append(catalog.version()).append("  \n");
        sb.append("**Total Tools:** ").append(catalog.size()).append("  \n\n");

        sb.append("## Categories\n\n");
        for (String category : catalog.categories()) {
            sb.append("- [").append(capitalize(category)).append("](#").append(category).append(")\n");
        }
        sb.append("\n");

        for (Map.Entry<String, List<ToolCatalogEntry>> entry : catalog.byCategory().entrySet()) {
            String category = entry.getKey();
            List<ToolCatalogEntry> tools = entry.getValue();

            sb.append("## ").append(capitalize(category)).append("\n\n");
            for (ToolCatalogEntry tool : tools) {
                sb.append("### `").append(tool.name()).append("`\n\n");
                sb.append(tool.description()).append("\n\n");
                sb.append("- **Destructive:** ").append(tool.destructive() ? "Yes" : "No").append("\n");
                if (!tool.requiredScopes().isEmpty()) {
                    sb.append("- **Required Scopes:** `")
                            .append(String.join("`, `", tool.requiredScopes()))
                            .append("`\n");
                }
                sb.append("\n");

                if (!tool.parameters().isEmpty()) {
                    sb.append("#### Parameters\n\n");
                    sb.append("| Name | Type | Required | Description |\n");
                    sb.append("|---|---|---|---|\n");
                    for (NormalizedParameter param : tool.parameters()) {
                        sb.append("| `").append(param.name()).append("` ")
                                .append("| `").append(param.type().name().toLowerCase()).append("` ")
                                .append("| ").append(param.required() ? "**Yes**" : "No").append(" ")
                                .append("| ").append(param.description().replace("|", "\\|")).append(" |\n");
                    }
                    sb.append("\n");
                }
            }
        }
        return sb.toString();
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}