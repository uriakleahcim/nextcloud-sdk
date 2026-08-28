package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;
import io.github.uriakleahcim.nextcloud.tool.api.ToolInputSchema;
import io.github.uriakleahcim.nextcloud.tool.api.ToolParameter;
import io.github.uriakleahcim.nextcloud.tool.api.ToolValueType;

public final class ToolDescriptorNormalizer {
    private ToolDescriptorNormalizer() {
    }

    public static ToolCatalogEntry normalize(ToolDescriptor descriptor) {
        Preconditions.requireNonNull(descriptor, "descriptor");
        String id = descriptor.id().value();
        String name = descriptor.name();
        String description = descriptor.description();
        String category = resolveCategory(descriptor);
        boolean destructive = descriptor.security().destructive();
        Set<String> requiredScopes = new TreeSet<>(descriptor.security().requiredScopes());

        List<NormalizedParameter> parameters = normalizeParameters(descriptor.inputSchema());
        Map<String, Object> inputJsonSchema = generateInputJsonSchema(descriptor.inputSchema(), parameters);

        Map<String, Object> metadata = new LinkedHashMap<>(descriptor.metadata());
        metadata.putIfAbsent("category", category);

        return new ToolCatalogEntry(
                id,
                name,
                category,
                description,
                destructive,
                requiredScopes,
                parameters,
                inputJsonSchema,
                Map.copyOf(metadata));
    }

    private static String resolveCategory(ToolDescriptor descriptor) {
        Object catObj = descriptor.metadata().get("category");
        if (catObj instanceof String text && !text.isBlank()) {
            return text.trim().toLowerCase();
        }
        String name = descriptor.name();
        if (name.startsWith("nextcloud.")) {
            String remainder = name.substring("nextcloud.".length());
            int dot = remainder.indexOf('.');
            if (dot > 0) {
                return remainder.substring(0, dot).toLowerCase();
            }
            return remainder.toLowerCase();
        }
        return "general";
    }

    private static List<NormalizedParameter> normalizeParameters(ToolInputSchema inputSchema) {
        if (inputSchema == null || inputSchema.parameters().isEmpty()) {
            return List.of();
        }
        List<NormalizedParameter> normalized = new ArrayList<>();
        for (ToolParameter param : inputSchema.parameters()) {
            Map<String, Object> schema = parameterJsonSchema(param);
            normalized.add(new NormalizedParameter(
                    param.name(),
                    param.type(),
                    param.required(),
                    param.description(),
                    param.allowedValues(),
                    param.defaultValue(),
                    schema,
                    param.metadata()));
        }
        return List.copyOf(normalized);
    }

    private static Map<String, Object> parameterJsonSchema(ToolParameter param) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", jsonSchemaType(param.type()));
        if (!param.description().isBlank()) {
            schema.put("description", param.description());
        }
        if (!param.allowedValues().isEmpty()) {
            schema.put("enum", param.allowedValues());
        }
        if (param.defaultValue() != null) {
            schema.put("default", param.defaultValue());
        }
        return Map.copyOf(schema);
    }

    private static String jsonSchemaType(ToolValueType type) {
        return switch (type) {
            case STRING -> "string";
            case INTEGER -> "integer";
            case NUMBER -> "number";
            case BOOLEAN -> "boolean";
            case ARRAY -> "array";
            case OBJECT -> "object";
        };
    }

    private static Map<String, Object> generateInputJsonSchema(ToolInputSchema inputSchema, List<NormalizedParameter> parameters) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("type", "object");
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        for (NormalizedParameter param : parameters) {
            properties.put(param.name(), param.schema());
            if (param.required()) {
                required.add(param.name());
            }
        }
        root.put("properties", properties);
        if (!required.isEmpty()) {
            root.put("required", required);
        }
        if (inputSchema != null) {
            root.put("additionalProperties", inputSchema.additionalProperties());
        } else {
            root.put("additionalProperties", false);
        }
        return Map.copyOf(root);
    }
}