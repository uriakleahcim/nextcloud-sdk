package io.github.uriakleahcim.nextcloud.security;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import io.github.uriakleahcim.nextcloud.core.id.AccountId;
import io.github.uriakleahcim.nextcloud.core.id.PrincipalId;

public final class AccountAccessPolicy {
    private final Map<PrincipalId, Set<AccountId>> explicitMappings;

    public AccountAccessPolicy() {
        this(Map.of());
    }

    public AccountAccessPolicy(Map<PrincipalId, Set<AccountId>> explicitMappings) {
        if (explicitMappings == null || explicitMappings.isEmpty()) {
            this.explicitMappings = Map.of();
        } else {
            Map<PrincipalId, Set<AccountId>> copy = new HashMap<>();
            explicitMappings.forEach((k, v) -> copy.put(k, v == null ? Set.of() : Set.copyOf(v)));
            this.explicitMappings = Collections.unmodifiableMap(copy);
        }
    }

    public boolean canUseAccount(Principal principal, AccountId requestedAccount, boolean accountAdmin) {
        if (principal == null || requestedAccount == null) {
            return false;
        }
        if (accountAdmin && !principal.admin()) {
            return false;
        }
        if (principal.admin()) {
            return true;
        }
        if (principal.id().value().equals(requestedAccount.value())) {
            return true;
        }
        Set<AccountId> allowed = explicitMappings.get(principal.id());
        return allowed != null && allowed.contains(requestedAccount);
    }
}
