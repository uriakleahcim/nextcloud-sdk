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
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolCatalogBuilderTest {

    @Test
    void buildCatalogGroupsAndSortsCorrectly() {
        ToolDescriptor fileTool = new ToolDescriptor(
                new ToolId("nextcloud.files.stat"),
                "nextcloud.files.stat",
                "Stat file",
                ToolInputSchema.empty(),
                ToolOutputSchema.object(),
                ToolSecurity.none(),
                Map.of()
        );

        ToolDescriptor shareTool = new ToolDescriptor(
                new ToolId("nextcloud.share.create"),
                "nextcloud.share.create",
                "Create share",
                ToolInputSchema.empty(),
                ToolOutputSchema.object(),
                ToolSecurity.none(),
                Map.of()
        );

        ToolDescriptor fileListTool = new ToolDescriptor(
                new ToolId("nextcloud.files.list"),
                "nextcloud.files.list",
                "List files",
                ToolInputSchema.empty(),
                ToolOutputSchema.object(),
                ToolSecurity.none(),
                Map.of()
        );

        ToolCatalog catalog = new ToolCatalogBuilder()
                .name("Test Catalog")
                .version("2.0.0")
                .addAll(List.of(fileTool, shareTool, fileListTool))
                .metadata("env", "test")
                .build();

        assertEquals("Test Catalog", catalog.name());
        assertEquals("2.0.0", catalog.version());
        assertEquals(3, catalog.size());
        assertFalse(catalog.isEmpty());

        assertEquals(Set.of("files", "share"), catalog.categories());
        assertEquals(2, catalog.forCategory("files").size());
        assertEquals("nextcloud.files.list", catalog.forCategory("files").get(0).name());
        assertEquals("nextcloud.files.stat", catalog.forCategory("files").get(1).name());
        assertEquals(1, catalog.forCategory("share").size());

        assertTrue(catalog.find("nextcloud.files.list").isPresent());
        assertTrue(catalog.find("NEXTCLOUD.SHARE.CREATE").isPresent());
        assertFalse(catalog.find("unknown").isPresent());

        Map<String, Object> map = catalog.toMap();
        assertEquals("Test Catalog", map.get("name"));
        assertEquals(3, map.get("totalTools"));
    }
}