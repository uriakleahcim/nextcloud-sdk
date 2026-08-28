package io.github.uriakleahcim.nextcloud.client;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.uriakleahcim.nextcloud.core.error.NextcloudApiException;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpHeadersBuilder;
import io.github.uriakleahcim.nextcloud.http.HttpMethod;
import io.github.uriakleahcim.nextcloud.http.HttpRequestSpec;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudLoginFlowClient {
    private static final String LOGIN_V2_INIT_PATH = "/index.php/login/v2";

    private final HttpClientAdapter httpClient;
    private final ObjectMapper objectMapper;

    public NextcloudLoginFlowClient(HttpClientAdapter httpClient) {
        this.httpClient = Preconditions.requireNonNull(httpClient, "http client");
        this.objectMapper = new ObjectMapper();
    }

    public LoginFlowInitiation initiate(URI baseUri) {
        Preconditions.requireNonNull(baseUri, "base uri");
        String normalized = baseUri.toString();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        URI initUri = URI.create(normalized + LOGIN_V2_INIT_PATH);
        Map<String, List<String>> headers = new HttpHeadersBuilder()
                .header("Accept", "application/json")
                .header("OCS-APIRequest", "true")
                .build();
        HttpRequestSpec request = new HttpRequestSpec(HttpMethod.POST, initUri, headers, new byte[0]);
        HttpResponseSpec response = send(request);
        if (response.statusCode() != 200) {
            throw new NextcloudApiException("login_flow_init_failed", "Failed to initiate login flow v2", response.statusCode());
        }
        try {
            JsonNode root = objectMapper.readTree(new String(response.body(), StandardCharsets.UTF_8));
            JsonNode poll = root.path("poll");
            String token = poll.path("token").asText();
            String endpoint = poll.path("endpoint").asText();
            String login = root.path("login").asText();
            if (token == null || token.isBlank() || endpoint == null || endpoint.isBlank() || login == null || login.isBlank()) {
                throw new NextcloudClientException("invalid_login_flow_payload", "Incomplete Login Flow v2 response");
            }
            return new LoginFlowInitiation(URI.create(login), URI.create(endpoint), token);
        } catch (IOException ex) {
            throw new NextcloudClientException("invalid_login_flow_json", "Could not parse login flow initiation JSON", ex);
        }
    }

    public Optional<LoginFlowResult> poll(LoginFlowInitiation initiation) {
        Preconditions.requireNonNull(initiation, "initiation");
        return poll(initiation.pollEndpoint(), initiation.token());
    }

    public Optional<LoginFlowResult> poll(URI pollEndpoint, String token) {
        Preconditions.requireNonNull(pollEndpoint, "pollEndpoint");
        Preconditions.requireNonBlank(token, "token");
        byte[] body = ("token=" + NextcloudHttpRequestFactory.encodePathSegment(token)).getBytes(StandardCharsets.UTF_8);
        Map<String, List<String>> headers = new HttpHeadersBuilder()
                .header("Accept", "application/json")
                .header("OCS-APIRequest", "true")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .build();
        HttpRequestSpec request = new HttpRequestSpec(HttpMethod.POST, pollEndpoint, headers, body);
        HttpResponseSpec response = send(request);
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        if (response.statusCode() != 200) {
            throw new NextcloudApiException("login_flow_poll_failed", "Login flow poll returned status " + response.statusCode(), response.statusCode());
        }
        try {
            JsonNode root = objectMapper.readTree(new String(response.body(), StandardCharsets.UTF_8));
            String server = root.path("server").asText();
            String loginName = root.path("loginName").asText();
            String appPassword = root.path("appPassword").asText();
            if (server == null || server.isBlank() || loginName == null || loginName.isBlank() || appPassword == null || appPassword.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new LoginFlowResult(server, loginName, appPassword));
        } catch (IOException ex) {
            throw new NextcloudClientException("invalid_login_flow_json", "Could not parse login flow poll JSON", ex);
        }
    }

    private HttpResponseSpec send(HttpRequestSpec request) {
        try {
            return httpClient.send(request);
        } catch (IOException ex) {
            throw new NextcloudClientException("login_flow_io_error", "Login flow request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new NextcloudClientException("login_flow_interrupted", "Login flow request was interrupted", ex);
        }
    }
}
