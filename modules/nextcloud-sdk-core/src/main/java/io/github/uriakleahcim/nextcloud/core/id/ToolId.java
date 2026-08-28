package io.github.uriakleahcim.nextcloud.core.id;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record ToolId(String value) {
    public ToolId {
        value = Preconditions.requireNonBlank(value, "tool id");
    }
}
