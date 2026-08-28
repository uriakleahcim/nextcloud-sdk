package io.github.uriakleahcim.nextcloud.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpMethod;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudVersionsClient extends AbstractNextcloudClient {
    private static final byte[] VERSIONS_PROPFIND_BODY = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d:propfind xmlns:d="DAV:">
              <d:prop>
                <d:getlastmodified/>
                <d:getetag/>
                <d:getcontenttype/>
                <d:getcontentlength/>
                <d:resourcetype/>
              </d:prop>
            </d:propfind>
            """.getBytes(StandardCharsets.UTF_8);

    private final WebDavParser parser;

    NextcloudVersionsClient(HttpClientAdapter httpClient, NextcloudHttpRequestFactory requests, WebDavParser parser) {
        super(httpClient, requests);
        this.parser = parser;
    }

    public List<FileVersion> list(NextcloudUser user, String fileId) {
        return list(Preconditions.requireNonNull(user, "user").id(), fileId);
    }

    public List<FileVersion> list(String userId, String fileId) {
        Preconditions.requireNonBlank(userId, "user id");
        Preconditions.requireNonBlank(fileId, "file id");
        String target = requests.webDavVersionsPath(userId, fileId, null);
        HttpResponseSpec response = sendExpecting(requests.webDavVersions(
                HttpMethod.PROPFIND,
                userId,
                fileId,
                null,
                Map.of("Depth", "1", "Content-Type", "application/xml; charset=utf-8"),
                VERSIONS_PROPFIND_BODY), 207);
        return parser.fileVersions(response.body()).stream()
                .filter(item -> !sameHref(item.href(), target))
                .toList();
    }

    public WebDavOperation restore(NextcloudUser user, String fileId, String versionId) {
        return restore(Preconditions.requireNonNull(user, "user").id(), fileId, versionId, null);
    }

    public WebDavOperation restore(NextcloudUser user, String fileId, String versionId, String destinationPath) {
        return restore(Preconditions.requireNonNull(user, "user").id(), fileId, versionId, destinationPath);
    }

    public WebDavOperation restore(String userId, String fileId, String versionId) {
        return restore(userId, fileId, versionId, null);
    }

    public WebDavOperation restore(String userId, String fileId, String versionId, String destinationPath) {
        Preconditions.requireNonBlank(userId, "user id");
        Preconditions.requireNonBlank(fileId, "file id");
        Preconditions.requireNonBlank(versionId, "version id");
        String dest = destinationPath == null || destinationPath.isBlank()
                ? requests.webDavVersionsRestoreDestinationUri(userId, fileId).toString()
                : requests.webDavVersionsRestoreDestinationUri(userId, destinationPath).toString();

        HttpResponseSpec response = sendExpecting(requests.webDavVersions(
                HttpMethod.MOVE,
                userId,
                fileId,
                versionId,
                Map.of("Destination", dest),
                null), 201, 204);
        return new WebDavOperation(HttpMethod.MOVE, fileId + "/" + versionId, response.statusCode());
    }

    public byte[] download(NextcloudUser user, String fileId, String versionId) {
        return download(Preconditions.requireNonNull(user, "user").id(), fileId, versionId);
    }

    public byte[] download(String userId, String fileId, String versionId) {
        Preconditions.requireNonBlank(userId, "user id");
        Preconditions.requireNonBlank(fileId, "file id");
        Preconditions.requireNonBlank(versionId, "version id");
        HttpResponseSpec response = sendExpecting(requests.webDavVersions(
                HttpMethod.GET,
                userId,
                fileId,
                versionId,
                Map.of(),
                null), 200);
        return response.body();
    }

    private static boolean sameHref(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        String normalizedLeft = left.endsWith("/") ? left.substring(0, left.length() - 1) : left;
        String normalizedRight = right.endsWith("/") ? right.substring(0, right.length() - 1) : right;
        return normalizedLeft.equalsIgnoreCase(normalizedRight)
                || normalizedLeft.endsWith(normalizedRight)
                || normalizedRight.endsWith(normalizedLeft);
    }
}