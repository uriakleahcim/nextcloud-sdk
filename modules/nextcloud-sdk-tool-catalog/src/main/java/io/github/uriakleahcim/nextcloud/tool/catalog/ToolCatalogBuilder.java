package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;

public final class ToolCatalogBuilder {
    private String name = "Nextcloud MCP Tool Catalog";
    private String version = "1.0.0";
    private final List<ToolDescriptor> descriptors = new ArrayList<>();
    private final Map<String, Object> metadata = new LinkedHashMap<>();

    public ToolCatalogBuilder name(String name) {
        this.name = Preconditions.requireNonBlank(name, "catalog name");
        return this;
    }

    public ToolCatalogBuilder version(String version) {
        this.version = Preconditions.requireNonBlank(version, "catalog version");
        return this;
    }

    public ToolCatalogBuilder add(ToolDescriptor descriptor) {
        if (descriptor != null) {
            this.descriptors.add(descriptor);
        }
        return this;
    }

    public ToolCatalogBuilder addAll(Iterable<ToolDescriptor> descriptors) {
        if (descriptors != null) {
            descriptors.forEach(this::add);
        }
        return this;
    }

    public ToolCatalogBuilder metadata(String key, Object value) {
        if (key != null && value != null) {
            this.metadata.put(key, value);
        }
        return this;
    }

    public ToolCatalog build() {
        List<ToolCatalogEntry> entries = descriptors.stream()
                .map(ToolDescriptorNormalizer::normalize)
                .sorted(Comparator.comparing(ToolCatalogEntry::category).thenComparing(ToolCatalogEntry::name))
                .toList();

        return new ToolCatalog(name, version, entries, null, Map.copyOf(metadata));
    }
}