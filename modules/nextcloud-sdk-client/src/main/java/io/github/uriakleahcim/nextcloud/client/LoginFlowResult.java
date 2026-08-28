package io.github.uriakleahcim.nextcloud.client;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record LoginFlowResult(String server, String loginName, String appPassword) {
    public LoginFlowResult {
        Preconditions.requireNonBlank(server, "server");
        Preconditions.requireNonBlank(loginName, "loginName");
        Preconditions.requireNonBlank(appPassword, "appPassword");
    }
}
