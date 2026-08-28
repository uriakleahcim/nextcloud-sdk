package io.github.uriakleahcim.nextcloud.tool.catalog;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import io.github.uriakleahcim.nextcloud.core.id.ToolId;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;
import io.github.uriakleahcim.nextcloud.tool.api.ToolInputSchema;
import io.github.uriakleahcim.nextcloud.tool.api.ToolOutputSchema;
import io.github.uriakleahcim.nextcloud.tool.api.ToolParameter;
import io.github.uriakleahcim.nextcloud.tool.api.ToolSecurity;
import io.github.uriakleahcim.nextcloud.tool.api.ToolValueType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolDescriptorNormalizerTest {

    @Test
    void normalizeSimpleDescriptor() {
        ToolDescriptor descriptor = new ToolDescriptor(
                new ToolId("nextcloud.files.list"),
                "nextcloud.files.list",
                "List files in a directory",
                new ToolInputSchema(List.of(
                        new ToolParameter("path", ToolValueType.STRING, true, "Target path", List.of(), "/", Map.of()),
                        new ToolParameter("depth", ToolValueType.INTEGER, false, "Listing depth", List.of(), 1, Map.of())
                ), false),
                ToolOutputSchema.object(),
                new ToolSecurity(Set.of("files.read"), false),
                Map.of("sampleMeta", "value")
        );

        ToolCatalogEntry entry = ToolDescriptorNormalizer.normalize(descriptor);

        assertEquals("nextcloud.files.list", entry.id());
        assertEquals("nextcloud.files.list", entry.name());
        assertEquals("files", entry.category());
        assertEquals("List files in a directory", entry.description());
        assertFalse(entry.destructive());
        assertEquals(Set.of("files.read"), entry.requiredScopes());
        assertEquals(2, entry.parameters().size());

        NormalizedParameter pathParam = entry.parameters().get(0);
        assertEquals("path", pathParam.name());
        assertEquals(ToolValueType.STRING, pathParam.type());
        assertTrue(pathParam.required());
        assertEquals("/", pathParam.defaultValue());

        Map<String, Object> jsonSchema = entry.inputJsonSchema();
        assertEquals("object", jsonSchema.get("type"));
        assertTrue(jsonSchema.containsKey("properties"));
        assertTrue(jsonSchema.containsKey("required"));
        assertEquals(List.of("path"), jsonSchema.get("required"));
        assertEquals(false, jsonSchema.get("additionalProperties"));
    }

    @Test
    void normalizeCategoryOverrideAndAllowedValues() {
        ToolDescriptor descriptor = new ToolDescriptor(
                new ToolId("custom.tool.action"),
                "custom.tool.action",
                "Performs custom action",
                new ToolInputSchema(List.of(
                        new ToolParameter("mode", ToolValueType.STRING, false, "Execution mode", List.of("fast", "safe"), "safe", Map.of())
                ), true),
                ToolOutputSchema.object(),
                new ToolSecurity(Set.of("admin"), true),
                Map.of("category", "custom-category")
        );

        ToolCatalogEntry entry = ToolDescriptorNormalizer.normalize(descriptor);

        assertEquals("custom-category", entry.category());
        assertTrue(entry.destructive());
        assertEquals(Set.of("admin"), entry.requiredScopes());
        assertEquals(1, entry.parameters().size());

        NormalizedParameter modeParam = entry.parameters().get(0);
        assertEquals(List.of("fast", "safe"), modeParam.allowedValues());

        Map<String, Object> schema = modeParam.schema();
        assertEquals("string", schema.get("type"));
        assertEquals(List.of("fast", "safe"), schema.get("enum"));
        assertEquals("safe", schema.get("default"));

        Map<String, Object> mcpMap = entry.toMcpToolMap();
        assertEquals("custom.tool.action", mcpMap.get("name"));
        assertNotNull(mcpMap.get("inputSchema"));
    }
}