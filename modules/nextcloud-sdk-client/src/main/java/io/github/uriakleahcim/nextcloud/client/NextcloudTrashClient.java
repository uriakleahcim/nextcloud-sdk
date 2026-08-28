package io.github.uriakleahcim.nextcloud.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpMethod;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudTrashClient extends AbstractNextcloudClient {
    private static final byte[] TRASH_PROPFIND_BODY = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d:propfind xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns" xmlns:oc="http://owncloud.org/ns">
              <d:prop>
                <d:getlastmodified/>
                <d:getetag/>
                <d:getcontenttype/>
                <d:getcontentlength/>
                <d:resourcetype/>
                <nc:trashbin-filename/>
                <nc:trashbin-original-location/>
                <nc:trashbin-deletion-time/>
                <oc:trashbin-filename/>
                <oc:trashbin-original-location/>
                <oc:trashbin-deletion-time/>
              </d:prop>
            </d:propfind>
            """.getBytes(StandardCharsets.UTF_8);

    private final WebDavParser parser;

    NextcloudTrashClient(HttpClientAdapter httpClient, NextcloudHttpRequestFactory requests, WebDavParser parser) {
        super(httpClient, requests);
        this.parser = parser;
    }

    public List<TrashItem> list(NextcloudUser user) {
        return list(Preconditions.requireNonNull(user, "user").id());
    }

    public List<TrashItem> list(String userId) {
        String target = requests.webDavTrashPath(userId, "");
        HttpResponseSpec response = sendExpecting(requests.webDavTrash(
                HttpMethod.PROPFIND,
                userId,
                "",
                Map.of("Depth", "1", "Content-Type", "application/xml; charset=utf-8"),
                TRASH_PROPFIND_BODY), 207);
        return parser.trashItems(response.body()).stream()
                .filter(item -> !sameHref(item.href(), target))
                .toList();
    }

    public WebDavOperation restore(NextcloudUser user, String trashId) {
        return restore(Preconditions.requireNonNull(user, "user").id(), trashId, null);
    }

    public WebDavOperation restore(NextcloudUser user, String trashId, String destinationPath) {
        return restore(Preconditions.requireNonNull(user, "user").id(), trashId, destinationPath);
    }

    public WebDavOperation restore(String userId, String trashId) {
        return restore(userId, trashId, null);
    }

    public WebDavOperation restore(String userId, String trashId, String destinationPath) {
        Preconditions.requireNonBlank(userId, "user id");
        Preconditions.requireNonBlank(trashId, "trash id");
        String dest = destinationPath == null || destinationPath.isBlank()
                ? requests.webDavTrashRestoreDestinationUri(userId, trashId).toString()
                : requests.webDavTrashRestoreDestinationUri(userId, destinationPath).toString();

        HttpResponseSpec response = sendExpecting(requests.webDavTrash(
                HttpMethod.MOVE,
                userId,
                trashId,
                Map.of("Destination", dest),
                null), 201, 204);
        return new WebDavOperation(HttpMethod.MOVE, trashId, response.statusCode());
    }

    public WebDavOperation delete(NextcloudUser user, String trashId) {
        return delete(Preconditions.requireNonNull(user, "user").id(), trashId);
    }

    public WebDavOperation delete(String userId, String trashId) {
        Preconditions.requireNonBlank(userId, "user id");
        Preconditions.requireNonBlank(trashId, "trash id");
        HttpResponseSpec response = sendExpecting(requests.webDavTrash(
                HttpMethod.DELETE,
                userId,
                trashId,
                Map.of(),
                null), 200, 204);
        return new WebDavOperation(HttpMethod.DELETE, trashId, response.statusCode());
    }

    public WebDavOperation empty(NextcloudUser user) {
        return empty(Preconditions.requireNonNull(user, "user").id());
    }

    public WebDavOperation empty(String userId) {
        Preconditions.requireNonBlank(userId, "user id");
        HttpResponseSpec response = sendExpecting(requests.webDavTrash(
                HttpMethod.DELETE,
                userId,
                "",
                Map.of(),
                null), 200, 204);
        return new WebDavOperation(HttpMethod.DELETE, "/trash", response.statusCode());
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