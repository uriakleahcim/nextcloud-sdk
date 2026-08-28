package io.github.uriakleahcim.nextcloud.client;

import java.net.URI;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record LoginFlowInitiation(URI loginUri, URI pollEndpoint, String token) {
    public LoginFlowInitiation {
        Preconditions.requireNonNull(loginUri, "loginUri");
        Preconditions.requireNonNull(pollEndpoint, "pollEndpoint");
        Preconditions.requireNonBlank(token, "token");
    }
}
