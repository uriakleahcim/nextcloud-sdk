package io.github.uriakleahcim.nextcloud.security;

import java.time.Instant;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.id.AccountId;
import io.github.uriakleahcim.nextcloud.core.id.InvocationId;
import io.github.uriakleahcim.nextcloud.core.id.ToolId;

public record AuditEvent(
        Instant occurredAt,
        InvocationId invocationId,
        ToolId toolId,
        AccountId accountId,
        String principalId,
        String outcome,
        Map<String, Object> attributes) {
    public AuditEvent {
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
