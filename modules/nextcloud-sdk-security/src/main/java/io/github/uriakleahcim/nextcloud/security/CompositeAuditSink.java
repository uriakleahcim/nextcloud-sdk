package io.github.uriakleahcim.nextcloud.security;

import java.util.List;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class CompositeAuditSink implements AuditSink {
    private final List<AuditSink> sinks;

    public CompositeAuditSink(List<AuditSink> sinks) {
        this.sinks = sinks == null ? List.of() : List.copyOf(sinks);
    }

    public static CompositeAuditSink of(AuditSink... sinks) {
        return new CompositeAuditSink(sinks == null ? List.of() : List.of(sinks));
    }

    @Override
    public void record(AuditEvent event) {
        if (event == null) {
            return;
        }
        for (AuditSink sink : sinks) {
            if (sink != null) {
                sink.record(event);
            }
        }
    }
}
