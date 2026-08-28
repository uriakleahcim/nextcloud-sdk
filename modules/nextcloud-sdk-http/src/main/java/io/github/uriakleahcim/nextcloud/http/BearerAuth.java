package io.github.uriakleahcim.nextcloud.http;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public final class BearerAuth {
    private BearerAuth() {
    }

    public static String authorizationHeader(String token) {
        return "Bearer " + Preconditions.requireNonBlank(token, "token");
    }
}
