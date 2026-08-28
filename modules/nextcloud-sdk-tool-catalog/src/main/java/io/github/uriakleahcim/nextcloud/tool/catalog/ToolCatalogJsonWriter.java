package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class ToolCatalogJsonWriter {
    private final ObjectMapper mapper;

    public ToolCatalogJsonWriter() {
        this(new ObjectMapper().findAndRegisterModules().enable(SerializationFeature.INDENT_OUTPUT));
    }

    public ToolCatalogJsonWriter(ObjectMapper mapper) {
        this.mapper = Preconditions.requireNonNull(mapper, "object mapper");
    }

    public String writeCatalog(ToolCatalog catalog) throws IOException {
        Preconditions.requireNonNull(catalog, "catalog");
        return mapper.writeValueAsString(catalog.toMap());
    }

    public String writeMcpTools(ToolCatalog catalog) throws IOException {
        Preconditions.requireNonNull(catalog, "catalog");
        List<Map<String, Object>> tools = catalog.tools().stream()
                .map(ToolCatalogEntry::toMcpToolMap)
                .toList();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("tools", tools);
        return mapper.writeValueAsString(root);
    }
}