package io.github.uriakleahcim.nextcloud.tool.runtime;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;
import io.github.uriakleahcim.nextcloud.tool.api.ToolHandler;

public record ToolRegistration(ToolDescriptor descriptor, ToolHandler handler) {
    public ToolRegistration {
        descriptor = Preconditions.requireNonNull(descriptor, "tool descriptor");
        handler = Preconditions.requireNonNull(handler, "tool handler");
    }
}
