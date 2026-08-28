package io.github.uriakleahcim.nextcloud.security;

import java.util.Optional;
import java.util.Set;

public final class ToolAccessPolicy {
    private final ScopeEvaluator evaluator;
    private final boolean denyDeleteByDefault;
    private final ConfirmationTokenEvaluator confirmationTokenEvaluator;

    public ToolAccessPolicy() {
        this(new ScopeEvaluator(), true, null);
    }

    public ToolAccessPolicy(ScopeEvaluator evaluator, boolean denyDeleteByDefault) {
        this(evaluator, denyDeleteByDefault, null);
    }

    public ToolAccessPolicy(ScopeEvaluator evaluator, boolean denyDeleteByDefault, ConfirmationTokenEvaluator confirmationTokenEvaluator) {
        this.evaluator = evaluator;
        this.denyDeleteByDefault = denyDeleteByDefault;
        this.confirmationTokenEvaluator = confirmationTokenEvaluator;
    }

    public boolean canInvoke(Principal principal, ToolPermission permission) {
        return canInvoke(principal, permission, null);
    }

    public boolean canInvoke(Principal principal, ToolPermission permission, String confirmationToken) {
        if (principal == null || permission == null) {
            return false;
        }

        Set<Scope> requiredScopes = evaluator.expand(permission.requiredScopes());

        boolean adminOperation = requiredScopes.stream().anyMatch(Scope::adminScope);
        if (adminOperation && !principal.admin()) {
            return false;
        }

        if (!evaluator.allows(principal.scopes(), requiredScopes)) {
            return false;
        }

        if (denyDeleteByDefault && permission.destructive()) {
            boolean hasDestructiveScope = principal.scopes().stream().anyMatch(s ->
                    s.destructive() || s.equals(Scopes.Risk.DESTRUCTIVE) || s.equals(Scopes.Risk.CRITICAL));
            if (!hasDestructiveScope) {
                return false;
            }
            if (confirmationTokenEvaluator != null) {
                return confirmationTokenEvaluator.validateAndConsume(confirmationToken, principal.id(), permission.toolId());
            }
        }

        return true;
    }

    public Optional<ConfirmationTokenEvaluator> confirmationTokens() {
        return Optional.ofNullable(confirmationTokenEvaluator);
    }
}
