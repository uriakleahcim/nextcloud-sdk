package io.github.uriakleahcim.nextcloud.tool.runtime;

import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.security.PrincipalContext;

public record ToolRuntimeContext(PrincipalContext principalContext, Map<String, Object> attributes) {
    public ToolRuntimeContext {
        principalContext = Preconditions.requireNonNull(principalContext, "principal context");
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
