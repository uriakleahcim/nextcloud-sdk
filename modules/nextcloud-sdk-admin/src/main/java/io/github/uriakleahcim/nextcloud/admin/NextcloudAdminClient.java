package io.github.uriakleahcim.nextcloud.admin;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudAdminClient {
    private final AdminAuthClient auth;
    private final NextcloudAdminUsersClient users;
    private final NextcloudAdminGroupsClient groups;
    private final NextcloudAdminAppsClient apps;
    private final NextcloudAdminSharesSupport shares;

    public NextcloudAdminClient(HttpClientAdapter httpClient, NextcloudAdminCredentials credentials) {
        HttpClientAdapter adapter = Preconditions.requireNonNull(httpClient, "http client");
        NextcloudAdminCredentials adminCredentials = Preconditions.requireNonNull(credentials, "credentials");
        NextcloudHttpRequestFactory requests = new NextcloudHttpRequestFactory(
                adminCredentials.baseUri(),
                adminCredentials.username(),
                adminCredentials.appPassword());
        AdminOcsParser ocsParser = new AdminOcsParser();
        this.auth = new AdminAuthClient(adapter, requests, ocsParser);
        this.users = new NextcloudAdminUsersClient(adapter, requests, ocsParser);
        this.groups = new NextcloudAdminGroupsClient(adapter, requests, ocsParser);
        this.apps = new NextcloudAdminAppsClient(adapter, requests, ocsParser);
        this.shares = new NextcloudAdminSharesSupport(adapter, adminCredentials);
    }

    public AdminAuthClient auth() {
        return auth;
    }

    public NextcloudAdminUsersClient users() {
        return users;
    }

    public NextcloudAdminGroupsClient groups() {
        return groups;
    }

    public NextcloudAdminAppsClient apps() {
        return apps;
    }

    public NextcloudAdminSharesSupport shares() {
        return shares;
    }
}
