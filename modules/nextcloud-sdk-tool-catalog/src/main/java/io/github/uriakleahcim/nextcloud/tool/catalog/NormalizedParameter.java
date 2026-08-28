package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.tool.api.ToolValueType;

public record NormalizedParameter(
        String name,
        ToolValueType type,
        boolean required,
        String description,
        List<String> allowedValues,
        Object defaultValue,
        Map<String, Object> schema,
        Map<String, Object> metadata) {
    public NormalizedParameter {
        name = Preconditions.requireNonBlank(name, "parameter name");
        type = Preconditions.requireNonNull(type, "parameter type");
        description = description == null ? "" : description.trim();
        allowedValues = allowedValues == null ? List.of() : List.copyOf(allowedValues);
        schema = schema == null ? Map.of() : Map.copyOf(schema);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("type", type.name().toLowerCase());
        map.put("required", required);
        map.put("description", description);
        if (!allowedValues.isEmpty()) {
            map.put("allowedValues", allowedValues);
        }
        if (defaultValue != null) {
            map.put("defaultValue", defaultValue);
        }
        if (!schema.isEmpty()) {
            map.put("schema", schema);
        }
        if (!metadata.isEmpty()) {
            map.put("metadata", metadata);
        }
        return Map.copyOf(map);
    }
}