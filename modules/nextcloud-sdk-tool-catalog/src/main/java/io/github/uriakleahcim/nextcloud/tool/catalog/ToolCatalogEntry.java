package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record ToolCatalogEntry(
        String id,
        String name,
        String category,
        String description,
        boolean destructive,
        Set<String> requiredScopes,
        List<NormalizedParameter> parameters,
        Map<String, Object> inputJsonSchema,
        Map<String, Object> metadata) {
    public ToolCatalogEntry {
        id = Preconditions.requireNonBlank(id, "tool id");
        name = Preconditions.requireNonBlank(name, "tool name");
        category = category == null || category.isBlank() ? "general" : category.trim().toLowerCase();
        description = description == null ? "" : description.trim();
        requiredScopes = requiredScopes == null ? Set.of() : Set.copyOf(requiredScopes);
        parameters = parameters == null ? List.of() : List.copyOf(parameters);
        inputJsonSchema = inputJsonSchema == null ? Map.of("type", "object", "properties", Map.of()) : Map.copyOf(inputJsonSchema);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("name", name);
        map.put("category", category);
        map.put("description", description);
        map.put("destructive", destructive);
        map.put("requiredScopes", requiredScopes);
        map.put("parameters", parameters.stream().map(NormalizedParameter::toMap).toList());
        map.put("inputSchema", inputJsonSchema);
        map.put("metadata", metadata);
        return Map.copyOf(map);
    }

    public Map<String, Object> toMcpToolMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("description", description);
        map.put("inputSchema", inputJsonSchema);
        return Map.copyOf(map);
    }
}