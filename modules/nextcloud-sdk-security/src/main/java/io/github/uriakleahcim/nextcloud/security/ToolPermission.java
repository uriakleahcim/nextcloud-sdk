package io.github.uriakleahcim.nextcloud.security;

import java.util.Set;

import io.github.uriakleahcim.nextcloud.core.id.ToolId;

public record ToolPermission(ToolId toolId, Set<Scope> requiredScopes, boolean destructive) {
    public ToolPermission {
        requiredScopes = requiredScopes == null ? Set.of() : Set.copyOf(requiredScopes);
    }
}
