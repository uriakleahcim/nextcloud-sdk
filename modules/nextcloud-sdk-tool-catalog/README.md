# Nextcloud MCP Tool Catalog

Provides normalized tool catalog models and multi-format exporters (JSON, MCP tools/list JSON, and Markdown) for discovering, inspecting, and documenting Nextcloud MCP tools.

## Key Components

- **`ToolCatalog`**: Immutable collection of normalized tool entries grouped by category.
- **`ToolCatalogEntry`**: Normalized tool descriptor containing metadata, security scopes, destructive flags, and standard JSON Schema input specifications.
- **`NormalizedParameter`**: Formatted parameter definition with types, defaults, enum constraints, and schema mappings.
- **`ToolDescriptorNormalizer`**: Normalizes raw `ToolDescriptor` objects into `ToolCatalogEntry` instances with automated category resolution and JSON schema construction.
- **`ToolCatalogBuilder`**: Fluent builder for assembling catalogs from tool descriptors and metadata.
- **`ToolCatalogJsonWriter`**: Serializes catalogs to formatted JSON and MCP-compatible `{"tools": [...]}` structures.
- **`ToolCatalogExporter`**: Unified exporter supporting JSON, MCP JSON, and Markdown export formats.