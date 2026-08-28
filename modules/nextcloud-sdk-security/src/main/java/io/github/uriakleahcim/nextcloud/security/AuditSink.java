package io.github.uriakleahcim.nextcloud.security;

@FunctionalInterface
public interface AuditSink {
    void record(AuditEvent event);

    default AuditSink andThen(AuditSink next) {
        if (next == null) {
            return this;
        }
        return event -> {
            this.record(event);
            next.record(event);
        };
    }

    static AuditSink noop() {
        return event -> {};
    }
}
