package io.github.uriakleahcim.nextcloud.tool.runtime;

import io.github.uriakleahcim.nextcloud.security.AuditEvent;

@FunctionalInterface
public interface ToolAuditSink {
    void record(AuditEvent event);

    static ToolAuditSink noop() {
        return event -> {
        };
    }
}
