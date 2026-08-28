package io.github.uriakleahcim.nextcloud.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import io.github.uriakleahcim.nextcloud.core.id.AccountId;
import io.github.uriakleahcim.nextcloud.core.id.InvocationId;
import io.github.uriakleahcim.nextcloud.core.id.PrincipalId;
import io.github.uriakleahcim.nextcloud.core.id.ToolId;
import io.github.uriakleahcim.nextcloud.core.util.StringMasks;

class SecurityPolicyTest {
    @Test
    void nonAdminCannotUseAdminAccount() {
        Principal principal = new Principal(new PrincipalId("main"), "Main", false, Set.of(Scopes.Files.READ));

        assertFalse(new AccountAccessPolicy().canUseAccount(principal, new AccountId("admin"), true));
    }

    @Test
    void explicitAccountMappingsAllowed() {
        PrincipalId principalId = new PrincipalId("user-a");
        AccountId accountId = new AccountId("shared-account");
        Principal principal = new Principal(principalId, "User A", false, Set.of(Scopes.Files.READ));
        AccountAccessPolicy policy = new AccountAccessPolicy(Map.of(principalId, Set.of(accountId)));

        assertTrue(policy.canUseAccount(principal, accountId, false));
        assertFalse(policy.canUseAccount(principal, new AccountId("other-account"), false));
    }

    @Test
    void destructiveToolRequiresDeleteScopeWhenDenyDeleteByDefault() {
        Principal principal = new Principal(new PrincipalId("main"), "Main", false, Set.of(Scopes.Files.READ));
        ToolPermission permission = new ToolPermission(new ToolId("nextcloud.files.delete"), Set.of(Scopes.Files.READ), true);

        assertFalse(new ToolAccessPolicy().canInvoke(principal, permission));
    }

    @Test
    void requiredScopesAllowToolInvocation() {
        ScopeEvaluator evaluator = new ScopeEvaluator();
        Principal principal = new Principal(
                new PrincipalId("main"),
                "Main",
                false,
                evaluator.expand(Set.of(Scopes.Files.READ, Scopes.Shares.READ, Scopes.Status.SET))
        );
        ToolPermission permission = new ToolPermission(new ToolId("nextcloud.files.list"), Set.of(Scopes.Files.READ), false);
        ToolPermission statusPermission = new ToolPermission(new ToolId("nextcloud.status.set"), Set.of(Scopes.Status.SET), false);

        assertTrue(new ToolAccessPolicy().canInvoke(principal, permission));
        assertTrue(new ToolAccessPolicy().canInvoke(principal, statusPermission));
    }

    @Test
    void confirmationTokenGateValidatesAndConsumes() {
        ConfirmationTokenEvaluator evaluator = new ConfirmationTokenEvaluator(Duration.ofMinutes(1));
        PrincipalId principalId = new PrincipalId("main");
        ToolId toolId = new ToolId("nextcloud.files.delete");
        Principal principal = new Principal(principalId, "Main", false, Set.of(Scopes.Files.READ, Scopes.Risk.DESTRUCTIVE));
        ToolPermission permission = new ToolPermission(toolId, Set.of(Scopes.Files.READ), true);

        ToolAccessPolicy policy = new ToolAccessPolicy(new ScopeEvaluator(), true, evaluator);

        // Without token -> false
        assertFalse(policy.canInvoke(principal, permission, null));

        // Generate token and invoke -> true
        String token = evaluator.generateToken(principalId, toolId);
        assertTrue(policy.canInvoke(principal, permission, token));

        // Token consumed on first use -> second call fails
        assertFalse(policy.canInvoke(principal, permission, token));
    }

    @Test
    void maskerRedactsKnownSecrets() {
        String masked = new SecretMasker().maskKnownSecrets("password=super-secret", Set.of("super-secret"));

        assertFalse(masked.contains("super-secret"));
        assertTrue(masked.contains("su********et"));
    }

    @Test
    void maskerRedactsPatterns() {
        SecretMasker masker = new SecretMasker();

        String authHeader = "Authorization: Basic dGVtcG86c2VjcmV0MTIz";
        assertEquals("Authorization: Basic ********", masker.maskText(authHeader));

        String urlWithCreds = "https://admin:mySecretPassword@nextcloud.local/remote.php/dav";
        assertEquals("https://admin:********@nextcloud.local/remote.php/dav", masker.maskText(urlWithCreds));

        String keyVal = "appPassword=verySecretAppPassword";
        assertTrue(masker.maskText(keyVal).startsWith("appPassword=ve"));
        assertFalse(masker.maskText(keyVal).contains("verySecretAppPassword"));
    }

    @Test
    void auditSinksRecordEvents() {
        InMemoryAuditSink memorySink = new InMemoryAuditSink();
        LoggingAuditSink loggingSink = new LoggingAuditSink();
        AuditSink composite = CompositeAuditSink.of(memorySink, loggingSink);

        AuditEvent event = new AuditEvent(
                null,
                new InvocationId("inv-123"),
                new ToolId("nextcloud.files.list"),
                new AccountId("main"),
                "user-1",
                "SUCCESS",
                Map.of("path", "/Documents"));

        composite.record(event);

        assertEquals(1, memorySink.size());
        assertEquals("inv-123", memorySink.events().get(0).invocationId().value());
        assertEquals("SUCCESS", memorySink.events().get(0).outcome());

        memorySink.clear();
        assertEquals(0, memorySink.size());
    }
}
