package io.github.uriakleahcim.nextcloud.client;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudClient {
    private final NextcloudUsersClient users;
    private final NextcloudFilesClient files;
    private final NextcloudSharesClient shares;
    private final NextcloudShareesClient sharees;
    private final NextcloudTrashClient trash;
    private final NextcloudVersionsClient versions;
    private final NextcloudCommentsClient comments;
    private final NextcloudUserStatusClient status;

    public NextcloudClient(HttpClientAdapter httpClient, NextcloudCredentials credentials) {
        HttpClientAdapter adapter = Preconditions.requireNonNull(httpClient, "http client");
        NextcloudCredentials nextcloudCredentials = Preconditions.requireNonNull(credentials, "credentials");
        NextcloudHttpRequestFactory requests = new NextcloudHttpRequestFactory(
                nextcloudCredentials.baseUri(),
                nextcloudCredentials.username(),
                nextcloudCredentials.appPassword());
        OcsParser ocsParser = new OcsParser();
        WebDavParser webDavParser = new WebDavParser();
        this.users = new NextcloudUsersClient(adapter, requests, ocsParser);
        this.files = new NextcloudFilesClient(adapter, requests, webDavParser);
        this.shares = new NextcloudSharesClient(adapter, requests, ocsParser);
        this.sharees = new NextcloudShareesClient(adapter, requests, ocsParser);
        this.trash = new NextcloudTrashClient(adapter, requests, webDavParser);
        this.versions = new NextcloudVersionsClient(adapter, requests, webDavParser);
        this.comments = new NextcloudCommentsClient(adapter, requests, webDavParser);
        this.status = new NextcloudUserStatusClient(adapter, requests, ocsParser);
    }

    public NextcloudUsersClient users() {
        return users;
    }

    public NextcloudFilesClient files() {
        return files;
    }

    public NextcloudSharesClient shares() {
        return shares;
    }

    public NextcloudShareesClient sharees() {
        return sharees;
    }

    public NextcloudTrashClient trash() {
        return trash;
    }

    public NextcloudVersionsClient versions() {
        return versions;
    }

    public NextcloudCommentsClient comments() {
        return comments;
    }

    public NextcloudUserStatusClient status() {
        return status;
    }

    public static NextcloudLoginFlowClient loginFlow(HttpClientAdapter httpClient) {
        return new NextcloudLoginFlowClient(httpClient);
    }
}
