package io.github.uriakleahcim.nextcloud.client;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpMethod;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudCommentsClient extends AbstractNextcloudClient {
    private static final byte[] COMMENTS_PROPFIND_BODY = """
            <?xml version="1.0" encoding="utf-8" ?>
            <d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">
              <d:prop>
                <oc:id />
                <oc:parentId />
                <oc:topmostParentId />
                <oc:childrenCount />
                <oc:message />
                <oc:verb />
                <oc:actorType />
                <oc:actorId />
                <oc:actorDisplayName />
                <oc:creationDateTime />
                <oc:latestChildDateTime />
                <oc:isUnread />
              </d:prop>
            </d:propfind>
            """.getBytes(StandardCharsets.UTF_8);

    private final WebDavParser parser;

    NextcloudCommentsClient(HttpClientAdapter httpClient, NextcloudHttpRequestFactory requests, WebDavParser parser) {
        super(httpClient, requests);
        this.parser = parser;
    }

    public List<CommentInfo> list(NextcloudUser user, String fileId) {
        return list(fileId);
    }

    public List<CommentInfo> list(String fileId) {
        Preconditions.requireNonBlank(fileId, "file id");
        String target = requests.webDavCommentsPath(fileId, null);
        HttpResponseSpec response = sendExpecting(requests.webDavComments(
                HttpMethod.PROPFIND,
                fileId,
                null,
                Map.of("Depth", "1", "Content-Type", "application/xml; charset=utf-8"),
                COMMENTS_PROPFIND_BODY), 207);
        return parser.comments(response.body()).stream()
                .filter(item -> !sameHref(item.href(), target))
                .toList();
    }

    public CommentInfo create(NextcloudUser user, String fileId, String message) {
        return create(fileId, Preconditions.requireNonNull(user, "user").id(), message);
    }

    public CommentInfo create(String fileId, String message) {
        return create(fileId, null, message);
    }

    public CommentInfo create(String fileId, String actorId, String message) {
        Preconditions.requireNonBlank(fileId, "file id");
        Preconditions.requireNonBlank(message, "message");
        String effectiveActorId = actorId == null || actorId.isBlank() ? "users" : actorId.trim();
        String jsonBody = String.format(
                "{\"actorType\":\"users\",\"actorId\":\"%s\",\"message\":\"%s\",\"verb\":\"comment\"}",
                escapeJson(effectiveActorId),
                escapeJson(message)
        );
        HttpResponseSpec response = sendExpecting(requests.webDavComments(
                HttpMethod.POST,
                fileId,
                null,
                Map.of("Content-Type", "application/json; charset=utf-8"),
                jsonBody.getBytes(StandardCharsets.UTF_8)), 200, 201, 204);

        String location = response.headers().get("Location") != null && !response.headers().get("Location").isEmpty()
                ? response.headers().get("Location").getFirst()
                : null;
        String commentId = null;
        if (location != null) {
            String trimmed = location.endsWith("/") ? location.substring(0, location.length() - 1) : location;
            int lastSlash = trimmed.lastIndexOf('/');
            commentId = lastSlash >= 0 ? trimmed.substring(lastSlash + 1) : trimmed;
        }
        if (response.body() != null && response.body().length > 0) {
            try {
                List<CommentInfo> parsed = parser.comments(response.body());
                if (!parsed.isEmpty()) {
                    return parsed.getFirst();
                }
            } catch (Exception ignored) {
            }
        }
        return new CommentInfo(
                commentId,
                "0",
                "0",
                0,
                message,
                "comment",
                "users",
                effectiveActorId,
                effectiveActorId,
                null,
                null,
                false,
                location
        );
    }

    public WebDavOperation update(NextcloudUser user, String fileId, String commentId, String message) {
        return update(fileId, commentId, message);
    }

    public WebDavOperation update(String fileId, String commentId, String message) {
        Preconditions.requireNonBlank(fileId, "file id");
        Preconditions.requireNonBlank(commentId, "comment id");
        Preconditions.requireNonBlank(message, "message");
        String xml = """
                <?xml version="1.0" encoding="utf-8" ?>
                <d:propertyupdate xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">
                  <d:set>
                    <d:prop>
                      <oc:message>%s</oc:message>
                    </d:prop>
                  </d:set>
                </d:propertyupdate>
                """.formatted(escapeXml(message));
        HttpResponseSpec response = sendExpecting(requests.webDavComments(
                HttpMethod.PROPPATCH,
                fileId,
                commentId,
                Map.of("Content-Type", "application/xml; charset=utf-8"),
                xml.getBytes(StandardCharsets.UTF_8)), 200, 204, 207);
        return new WebDavOperation(HttpMethod.PROPPATCH, fileId + "/" + commentId, response.statusCode());
    }

    public WebDavOperation delete(NextcloudUser user, String fileId, String commentId) {
        return delete(fileId, commentId);
    }

    public WebDavOperation delete(String fileId, String commentId) {
        Preconditions.requireNonBlank(fileId, "file id");
        Preconditions.requireNonBlank(commentId, "comment id");
        HttpResponseSpec response = sendExpecting(requests.webDavComments(
                HttpMethod.DELETE,
                fileId,
                commentId,
                Map.of(),
                null), 200, 204);
        return new WebDavOperation(HttpMethod.DELETE, fileId + "/" + commentId, response.statusCode());
    }

    public WebDavOperation markRead(NextcloudUser user, String fileId, String dateTime) {
        return markRead(fileId, dateTime);
    }

    public WebDavOperation markRead(String fileId, String dateTime) {
        Preconditions.requireNonBlank(fileId, "file id");
        String effectiveDateTime = dateTime == null || dateTime.isBlank()
                ? Instant.now().toString()
                : dateTime.trim();
        String xml = """
                <?xml version="1.0" encoding="utf-8" ?>
                <d:propertyupdate xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">
                  <d:set>
                    <d:prop>
                      <oc:readMarker>%s</oc:readMarker>
                    </d:prop>
                  </d:set>
                </d:propertyupdate>
                """.formatted(escapeXml(effectiveDateTime));
        HttpResponseSpec response = sendExpecting(requests.webDavComments(
                HttpMethod.PROPPATCH,
                fileId,
                null,
                Map.of("Content-Type", "application/xml; charset=utf-8"),
                xml.getBytes(StandardCharsets.UTF_8)), 200, 204, 207);
        return new WebDavOperation(HttpMethod.PROPPATCH, fileId, response.statusCode());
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

    private static String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}