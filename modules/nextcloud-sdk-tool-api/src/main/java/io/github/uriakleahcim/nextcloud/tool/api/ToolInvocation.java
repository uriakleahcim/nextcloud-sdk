package io.github.uriakleahcim.nextcloud.tool.api;

import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.id.ToolId;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record ToolInvocation(ToolId toolId, ToolInvocationContext context, Map<String, Object> arguments) {
    public ToolInvocation {
        toolId = Preconditions.requireNonNull(toolId, "tool id");
        context = Preconditions.requireNonNull(context, "invocation context");
        arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
    }
}
