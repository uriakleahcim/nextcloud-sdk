package io.github.uriakleahcim.nextcloud.security;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import io.github.uriakleahcim.nextcloud.core.id.PrincipalId;
import io.github.uriakleahcim.nextcloud.core.id.ToolId;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class ConfirmationTokenEvaluator {
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);
    private final SecureRandom random = new SecureRandom();
    private final Duration ttl;
    private final Map<String, TokenEntry> tokenStore = new ConcurrentHashMap<>();

    public record TokenEntry(String token, PrincipalId principalId, ToolId toolId, Instant expiresAt) {
        public boolean isExpired(Instant now) {
            return now.isAfter(expiresAt);
        }
    }

    public ConfirmationTokenEvaluator() {
        this(DEFAULT_TTL);
    }

    public ConfirmationTokenEvaluator(Duration ttl) {
        this.ttl = Preconditions.requireNonNull(ttl, "ttl");
    }

    public String generateToken(PrincipalId principalId, ToolId toolId) {
        Preconditions.requireNonNull(principalId, "principalId");
        Preconditions.requireNonNull(toolId, "toolId");
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenStore.put(token, new TokenEntry(token, principalId, toolId, Instant.now().plus(ttl)));
        return token;
    }

    public boolean validateAndConsume(String token, PrincipalId principalId, ToolId toolId) {
        if (token == null || token.isBlank() || principalId == null || toolId == null) {
            return false;
        }
        TokenEntry entry = tokenStore.remove(token);
        if (entry == null) {
            return false;
        }
        Instant now = Instant.now();
        if (entry.isExpired(now)) {
            return false;
        }
        return entry.principalId().equals(principalId) && entry.toolId().equals(toolId);
    }

    public void purgeExpired() {
        Instant now = Instant.now();
        tokenStore.entrySet().removeIf(e -> e.getValue().isExpired(now));
    }
}
