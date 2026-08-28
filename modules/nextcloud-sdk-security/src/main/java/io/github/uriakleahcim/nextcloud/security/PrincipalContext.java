package io.github.uriakleahcim.nextcloud.security;

import io.github.uriakleahcim.nextcloud.core.id.AccountId;
import io.github.uriakleahcim.nextcloud.core.id.InvocationId;

public record PrincipalContext(Principal principal, AccountId accountId, InvocationId invocationId) {
}
