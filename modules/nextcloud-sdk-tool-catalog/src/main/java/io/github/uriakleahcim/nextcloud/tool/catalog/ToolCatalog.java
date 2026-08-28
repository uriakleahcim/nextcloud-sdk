package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record ToolCatalog(
        String name,
        String version,
        List<ToolCatalogEntry> tools,
        Map<String, List<ToolCatalogEntry>> byCategory,
        Map<String, Object> metadata) {
    public ToolCatalog {
        name = Preconditions.requireNonBlank(name, "catalog name");
        version = version == null || version.isBlank() ? "1.0.0" : version.trim();
        tools = tools == null ? List.of() : List.copyOf(tools);
        if (byCategory == null) {
            Map<String, List<ToolCatalogEntry>> grouped = tools.stream()
                    .collect(Collectors.groupingBy(
                            ToolCatalogEntry::category,
                            LinkedHashMap::new,
                            Collectors.collectingAndThen(Collectors.toList(), List::copyOf)));
            byCategory = Map.copyOf(grouped);
        } else {
            byCategory = Map.copyOf(byCategory);
        }
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public int size() {
        return tools.size();
    }

    public boolean isEmpty() {
        return tools.isEmpty();
    }

    public Optional<ToolCatalogEntry> find(String toolName) {
        if (toolName == null || toolName.isBlank()) {
            return Optional.empty();
        }
        return tools.stream()
                .filter(tool -> tool.name().equalsIgnoreCase(toolName.trim()) || tool.id().equalsIgnoreCase(toolName.trim()))
                .findFirst();
    }

    public Set<String> categories() {
        return byCategory.keySet();
    }

    public List<ToolCatalogEntry> forCategory(String category) {
        if (category == null) {
            return List.of();
        }
        return byCategory.getOrDefault(category.trim().toLowerCase(), List.of());
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("version", version);
        map.put("totalTools", size());
        map.put("categories", categories());
        map.put("tools", tools.stream().map(ToolCatalogEntry::toMap).toList());
        map.put("metadata", metadata);
        return Map.copyOf(map);
    }
}