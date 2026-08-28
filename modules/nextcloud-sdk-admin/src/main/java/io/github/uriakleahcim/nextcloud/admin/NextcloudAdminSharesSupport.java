package io.github.uriakleahcim.nextcloud.admin;

import io.github.uriakleahcim.nextcloud.client.NextcloudClient;
import io.github.uriakleahcim.nextcloud.client.NextcloudCredentials;
import io.github.uriakleahcim.nextcloud.client.NextcloudSharesClient;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;

public final class NextcloudAdminSharesSupport {
    private final NextcloudClient client;

    NextcloudAdminSharesSupport(HttpClientAdapter httpClient, NextcloudAdminCredentials credentials) {
        NextcloudAdminCredentials adminCredentials = Preconditions.requireNonNull(credentials, "credentials");
        NextcloudCredentials shareCredentials = new NextcloudCredentials(
                adminCredentials.accountId(),
                adminCredentials.baseUri(),
                adminCredentials.username(),
                adminCredentials.appPassword());
        this.client = new NextcloudClient(Preconditions.requireNonNull(httpClient, "http client"), shareCredentials);
    }

    public NextcloudSharesClient shares() {
        return client.shares();
    }
}
