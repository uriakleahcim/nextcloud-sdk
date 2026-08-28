package io.github.uriakleahcim.nextcloud.security;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class LoggingAuditSink implements AuditSink {
    private final Logger logger;
    private final SecretMasker masker;

    public LoggingAuditSink() {
        this(System.getLogger(LoggingAuditSink.class.getName()), new SecretMasker());
    }

    public LoggingAuditSink(Logger logger, SecretMasker masker) {
        this.logger = Preconditions.requireNonNull(logger, "logger");
        this.masker = Preconditions.requireNonNull(masker, "masker");
    }

    @Override
    public void record(AuditEvent event) {
        if (event == null) {
            return;
        }
        String tool = event.toolId() != null ? event.toolId().value() : "unknown";
        String account = event.accountId() != null ? event.accountId().value() : "unknown";
        String principal = event.principalId() != null ? event.principalId() : "anonymous";
        String outcome = event.outcome() != null ? event.outcome() : "unspecified";
        String attributes = masker.mask(event.attributes().toString());

        logger.log(Level.INFO, "[AUDIT] tool={0} account={1} principal={2} outcome={3} attributes={4}",
                tool, account, principal, outcome, attributes);
    }
}
