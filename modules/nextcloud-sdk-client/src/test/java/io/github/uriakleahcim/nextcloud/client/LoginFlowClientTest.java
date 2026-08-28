package io.github.uriakleahcim.nextcloud.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpRequestSpec;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;

class LoginFlowClientTest {

    @Test
    void initiateLoginFlowParsesResponse() {
        String initJson = """
                {
                  "poll": {
                    "token": "tok-abc-123",
                    "endpoint": "https://nextcloud.local/index.php/login/v2/poll"
                  },
                  "login": "https://nextcloud.local/index.php/login/v2/flow/tok-abc-123"
                }
                """;

        HttpClientAdapter client = request -> new HttpResponseSpec(
                200,
                Map.of("content-type", List.of("application/json")),
                initJson.getBytes(StandardCharsets.UTF_8));

        NextcloudLoginFlowClient flowClient = NextcloudClient.loginFlow(client);
        LoginFlowInitiation initiation = flowClient.initiate(URI.create("https://nextcloud.local"));

        assertEquals("tok-abc-123", initiation.token());
        assertEquals("https://nextcloud.local/index.php/login/v2/poll", initiation.pollEndpoint().toString());
        assertEquals("https://nextcloud.local/index.php/login/v2/flow/tok-abc-123", initiation.loginUri().toString());
    }

    @Test
    void pollReturnsEmptyOn404() {
        HttpClientAdapter client = request -> new HttpResponseSpec(
                404,
                Map.of("content-type", List.of("application/json")),
                new byte[0]);

        NextcloudLoginFlowClient flowClient = NextcloudClient.loginFlow(client);
        Optional<LoginFlowResult> result = flowClient.poll(
                URI.create("https://nextcloud.local/index.php/login/v2/poll"),
                "tok-pending");

        assertTrue(result.isEmpty());
    }

    @Test
    void pollReturnsCredentialsOnSuccess() {
        String pollJson = """
                {
                  "server": "https://nextcloud.local",
                  "loginName": "tempo",
                  "appPassword": "generated-secret-app-pwd"
                }
                """;

        HttpClientAdapter client = request -> new HttpResponseSpec(
                200,
                Map.of("content-type", List.of("application/json")),
                pollJson.getBytes(StandardCharsets.UTF_8));

        NextcloudLoginFlowClient flowClient = NextcloudClient.loginFlow(client);
        Optional<LoginFlowResult> result = flowClient.poll(
                URI.create("https://nextcloud.local/index.php/login/v2/poll"),
                "tok-granted");

        assertTrue(result.isPresent());
        assertEquals("https://nextcloud.local", result.get().server());
        assertEquals("tempo", result.get().loginName());
        assertEquals("generated-secret-app-pwd", result.get().appPassword());
    }
}
