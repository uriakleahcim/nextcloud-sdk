package io.github.uriakleahcim.nextcloud.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import io.github.uriakleahcim.nextcloud.http.BasicAuth;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpMethod;
import io.github.uriakleahcim.nextcloud.http.HttpRequestSpec;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;

class NextcloudClientTest {
    @Test
    void currentUserUsesOcsHeadersAndKeepsDisplayNameSeparateFromUserId() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {"ocs":{"meta":{"status":"ok","statuscode":100,"message":"OK"},"data":{
                  "id":"temporary",
                  "display-name":"tempo",
                  "email":null,
                  "enabled":true
                }}}
                """));
        NextcloudClient client = client(http);

        NextcloudUser user = client.users().currentUser();

        assertEquals("temporary", user.id());
        assertEquals("tempo", user.displayName());
        HttpRequestSpec request = http.requests().getFirst();
        assertEquals(HttpMethod.GET, request.method());
        assertEquals("https://cloud.example.com/ocs/v1.php/cloud/user", request.uri().toString());
        assertHeader(request, "OCS-APIRequest", "true");
        assertHeader(request, "Accept", "application/json");
        assertHeader(request, "Authorization", BasicAuth.authorizationHeader("temporary", "app-password"));
    }

    @Test
    void webDavListUsesCurrentUserIdPathAndParsesMultistatus() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {"ocs":{"meta":{"status":"ok","statuscode":100,"message":"OK"},"data":{
                  "id":"temporary",
                  "display-name":"tempo"
                }}}
                """));
        http.enqueue(xml("""
                <?xml version="1.0" encoding="utf-8"?>
                <d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">
                  <d:response>
                    <d:href>/remote.php/dav/files/temporary/Codex%20Scratch/</d:href>
                    <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
                  </d:response>
                  <d:response>
                    <d:href>/remote.php/dav/files/temporary/Codex%20Scratch/note%201.txt</d:href>
                    <d:propstat><d:prop>
                      <d:getcontentlength>5</d:getcontentlength>
                      <d:getcontenttype>text/plain</d:getcontenttype>
                      <d:getetag>&quot;abc&quot;</d:getetag>
                      <oc:favorite>1</oc:favorite>
                      <oc:permissions>RGDNVW</oc:permissions>
                      <oc:owner-id>temporary</oc:owner-id>
                      <oc:owner-display-name>tempo</oc:owner-display-name>
                    </d:prop></d:propstat>
                  </d:response>
                </d:multistatus>
                """));
        NextcloudClient client = client(http);

        NextcloudUser user = client.users().currentUser();
        List<WebDavResource> resources = client.files().list(user, "/Codex Scratch");

        assertEquals(1, resources.size());
        WebDavResource file = resources.getFirst();
        assertEquals("note 1.txt", file.name());
        assertEquals(5L, file.size());
        assertEquals("text/plain", file.contentType());
        assertEquals(1, file.favorite());
        assertEquals("temporary", file.ownerId());

        HttpRequestSpec propfind = http.requests().get(1);
        assertEquals(HttpMethod.PROPFIND, propfind.method());
        assertEquals("https://cloud.example.com/remote.php/dav/files/temporary/Codex%20Scratch/", propfind.uri().toString());
        assertFalse(propfind.uri().toString().contains("/tempo/"));
        assertHeader(propfind, "Depth", "1");
    }

    @Test
    void webDavWriteOperationsUseCollectionSlashAndReturnBodyBytes() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(empty(201));
        http.enqueue(empty(201));
        http.enqueue(new HttpResponseSpec(200, Map.of(), "hello".getBytes(StandardCharsets.UTF_8)));
        NextcloudClient client = client(http);

        WebDavOperation mkdir = client.files().mkdir("temporary", "/CodexScratch");
        WebDavOperation upload = client.files().upload("temporary", "/CodexScratch/file.txt", "hello".getBytes(StandardCharsets.UTF_8));
        byte[] downloaded = client.files().download("temporary", "/CodexScratch/file.txt");

        assertEquals(201, mkdir.statusCode());
        assertEquals(201, upload.statusCode());
        assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), downloaded);
        assertEquals("https://cloud.example.com/remote.php/dav/files/temporary/CodexScratch/", http.requests().get(0).uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/files/temporary/CodexScratch/file.txt", http.requests().get(1).uri().toString());
    }

    @Test
    void sharesAndShareesUseOcsV2Shapes() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {"ocs":{"meta":{"status":"ok","statuscode":100,"message":"OK"},"data":{
                  "id":"42",
                  "path":"/CodexScratch/file.txt",
                  "share_type":3,
                  "url":"https://cloud.example.com/s/abc",
                  "permissions":1,
                  "token":"abc"
                }}}
                """));
        http.enqueue(json("""
                {"ocs":{"meta":{"status":"ok","statuscode":100,"message":"OK"},"data":{
                  "exact":{"users":[{"label":"Michael","value":{"shareWith":"temporary"},"shareType":0}]},
                  "users":[{"label":"Other","value":{"shareWith":"other"},"shareType":0}]
                }}}
                """));
        NextcloudClient client = client(http);

        ShareInfo share = client.shares().createShare(ShareCreateRequest.publicLink("/CodexScratch/file.txt", SharePermission.READ));
        List<Sharee> sharees = client.sharees().search("temp", "file", 1, 25);

        assertEquals("42", share.id());
        assertEquals("https://cloud.example.com/s/abc", share.url());
        HttpRequestSpec create = http.requests().get(0);
        assertEquals(HttpMethod.POST, create.method());
        assertEquals("https://cloud.example.com/ocs/v2.php/apps/files_sharing/api/v1/shares", create.uri().toString());
        assertEquals("path=%2FCodexScratch%2Ffile.txt&shareType=3&permissions=1", body(create));
        assertHeader(create, "Content-Type", "application/x-www-form-urlencoded");

        assertEquals(2, sharees.size());
        assertEquals("users", sharees.getFirst().kind());
        assertTrue(http.requests().get(1).uri().toString().contains("search=temp"));
        assertTrue(http.requests().get(1).uri().toString().contains("perPage=25"));
    }

    @Test
    void ocsV2StatusCode200IsHandledSuccessfully() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {"ocs":{"meta":{"status":"ok","statuscode":200,"message":"OK"},"data":{
                  "id":"43",
                  "path":"/CodexScratch/file2.txt",
                  "share_type":3,
                  "url":"https://cloud.example.com/s/xyz",
                  "permissions":1,
                  "token":"xyz"
                }}}
                """));
        NextcloudClient client = client(http);

        ShareInfo share = client.shares().createShare(ShareCreateRequest.publicLink("/CodexScratch/file2.txt", SharePermission.READ));
        assertEquals("43", share.id());
        assertEquals("https://cloud.example.com/s/xyz", share.url());
    }

    @Test
    void trashListAndParseProps() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(xml("""
                <?xml version="1.0" encoding="utf-8"?>
                <d:multistatus xmlns:d="DAV:" xmlns:nc="http://nextcloud.org/ns" xmlns:oc="http://owncloud.org/ns">
                  <d:response>
                    <d:href>/remote.php/dav/trashbin/temporary/trash/</d:href>
                    <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
                  </d:response>
                  <d:response>
                    <d:href>/remote.php/dav/trashbin/temporary/trash/deleted-note.txt.d1687839201</d:href>
                    <d:propstat><d:prop>
                      <d:getcontentlength>42</d:getcontentlength>
                      <d:getcontenttype>text/plain</d:getcontenttype>
                      <d:getetag>&quot;etag-trash-1&quot;</d:getetag>
                      <d:getlastmodified>Fri, 27 Jun 2026 10:00:00 GMT</d:getlastmodified>
                      <nc:trashbin-filename>deleted-note.txt</nc:trashbin-filename>
                      <nc:trashbin-original-location>Documents/deleted-note.txt</nc:trashbin-original-location>
                      <nc:trashbin-deletion-time>1687839201</nc:trashbin-deletion-time>
                    </d:prop></d:propstat>
                  </d:response>
                </d:multistatus>
                """));
        NextcloudClient client = client(http);

        List<TrashItem> items = client.trash().list("temporary");

        assertEquals(1, items.size());
        TrashItem item = items.getFirst();
        assertEquals("deleted-note.txt.d1687839201", item.trashId());
        assertEquals("deleted-note.txt", item.originalName());
        assertEquals("Documents/deleted-note.txt", item.originalLocation());
        assertEquals(42L, item.size());
        assertEquals(1687839201L, item.deletionTime());
        assertEquals("text/plain", item.contentType());

        HttpRequestSpec propfind = http.requests().getFirst();
        assertEquals(HttpMethod.PROPFIND, propfind.method());
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash", propfind.uri().toString());
        assertHeader(propfind, "Depth", "1");
    }

    @Test
    void trashRestoreDeleteAndEmptyOperations() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(empty(201));
        http.enqueue(empty(204));
        http.enqueue(empty(204));
        NextcloudClient client = client(http);

        WebDavOperation restore = client.trash().restore("temporary", "file.txt.d123", "restored/file.txt");
        WebDavOperation delete = client.trash().delete("temporary", "file.txt.d123");
        WebDavOperation empty = client.trash().empty("temporary");

        assertEquals(201, restore.statusCode());
        assertEquals(204, delete.statusCode());
        assertEquals(204, empty.statusCode());

        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash/file.txt.d123", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.MOVE, http.requests().get(0).method());
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/restore/restored/file.txt", http.requests().get(0).headers().get("Destination").getFirst());

        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash/file.txt.d123", http.requests().get(1).uri().toString());
        assertEquals(HttpMethod.DELETE, http.requests().get(1).method());

        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash", http.requests().get(2).uri().toString());
        assertEquals(HttpMethod.DELETE, http.requests().get(2).method());
    }

    @Test
    void versionsListAndParseProps() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(xml("""
                <?xml version="1.0" encoding="UTF-8"?>
                <d:multistatus xmlns:d="DAV:">
                  <d:response>
                    <d:href>/remote.php/dav/versions/temporary/versions/12345/</d:href>
                    <d:propstat>
                      <d:prop>
                        <d:resourcetype><d:collection/></d:resourcetype>
                      </d:prop>
                      <d:status>HTTP/1.1 200 OK</d:status>
                    </d:propstat>
                  </d:response>
                  <d:response>
                    <d:href>/remote.php/dav/versions/temporary/versions/12345/1687839201</d:href>
                    <d:propstat>
                      <d:prop>
                        <d:getlastmodified>Tue, 27 Jun 2026 04:13:21 GMT</d:getlastmodified>
                        <d:getcontentlength>128</d:getcontentlength>
                        <d:getcontenttype>text/plain</d:getcontenttype>
                        <d:getetag>"ver-etag-1"</d:getetag>
                        <d:resourcetype/>
                      </d:prop>
                      <d:status>HTTP/1.1 200 OK</d:status>
                    </d:propstat>
                  </d:response>
                </d:multistatus>
                """));
        NextcloudClient client = client(http);

        List<FileVersion> versions = client.versions().list("temporary", "12345");

        assertEquals(1, versions.size());
        FileVersion version = versions.getFirst();
        assertEquals("12345", version.fileId());
        assertEquals("1687839201", version.versionId());
        assertEquals(1687839201L, version.timestamp());
        assertEquals(128L, version.size());
        assertEquals("text/plain", version.contentType());
        assertEquals("\"ver-etag-1\"", version.etag());

        HttpRequestSpec propfind = http.requests().getFirst();
        assertEquals(HttpMethod.PROPFIND, propfind.method());
        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/versions/12345", propfind.uri().toString());
        assertHeader(propfind, "Depth", "1");
    }

    @Test
    void versionRestoreAndDownloadOperations() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(empty(201));
        http.enqueue(new HttpResponseSpec(200, Map.of("Content-Type", List.of("text/plain")), "historical text content".getBytes(StandardCharsets.UTF_8)));
        NextcloudClient client = client(http);

        WebDavOperation restore = client.versions().restore("temporary", "12345", "1687839201", "Documents/notes.txt");
        byte[] downloaded = client.versions().download("temporary", "12345", "1687839201");

        assertEquals(201, restore.statusCode());
        assertEquals("historical text content", new String(downloaded, StandardCharsets.UTF_8));

        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/versions/12345/1687839201", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.MOVE, http.requests().get(0).method());
        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/restore/Documents/notes.txt", http.requests().get(0).headers().get("Destination").getFirst());

        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/versions/12345/1687839201", http.requests().get(1).uri().toString());
        assertEquals(HttpMethod.GET, http.requests().get(1).method());
    }

    @Test
    void commentsListAndParseProps() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(xml("""
                <?xml version="1.0" encoding="UTF-8"?>
                <d:multistatus xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns">
                  <d:response>
                    <d:href>/remote.php/dav/comments/files/12345</d:href>
                    <d:propstat>
                      <d:prop>
                        <d:resourcetype><d:collection/></d:resourcetype>
                      </d:prop>
                      <d:status>HTTP/1.1 200 OK</d:status>
                    </d:propstat>
                  </d:response>
                  <d:response>
                    <d:href>/remote.php/dav/comments/files/12345/101</d:href>
                    <d:propstat>
                      <d:prop>
                        <oc:id>101</oc:id>
                        <oc:parentId>0</oc:parentId>
                        <oc:topmostParentId>0</oc:topmostParentId>
                        <oc:childrenCount>0</oc:childrenCount>
                        <oc:message>Reviewed and approved!</oc:message>
                        <oc:verb>comment</oc:verb>
                        <oc:actorType>users</oc:actorType>
                        <oc:actorId>temporary</oc:actorId>
                        <oc:actorDisplayName>tempo</oc:actorDisplayName>
                        <oc:creationDateTime>2026-06-27T12:00:00Z</oc:creationDateTime>
                        <oc:isUnread>false</oc:isUnread>
                      </d:prop>
                      <d:status>HTTP/1.1 200 OK</d:status>
                    </d:propstat>
                  </d:response>
                </d:multistatus>
                """));
        NextcloudClient client = client(http);

        List<CommentInfo> comments = client.comments().list("12345");

        assertEquals(1, comments.size());
        CommentInfo comment = comments.getFirst();
        assertEquals("101", comment.id());
        assertEquals("Reviewed and approved!", comment.message());
        assertEquals("temporary", comment.actorId());
        assertEquals("tempo", comment.actorDisplayName());
        assertEquals("2026-06-27T12:00:00Z", comment.creationDateTime());
        assertEquals(false, comment.isUnread());

        HttpRequestSpec propfind = http.requests().getFirst();
        assertEquals(HttpMethod.PROPFIND, propfind.method());
        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345", propfind.uri().toString());
        assertHeader(propfind, "Depth", "1");
    }

    @Test
    void commentsMutationOperations() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(new HttpResponseSpec(201, Map.of("Location", List.of("/remote.php/dav/comments/files/12345/202")), new byte[0]));
        http.enqueue(empty(207));
        http.enqueue(empty(204));
        http.enqueue(empty(207));
        NextcloudClient client = client(http);

        CommentInfo created = client.comments().create("12345", "temporary", "New comment");
        WebDavOperation updated = client.comments().update("12345", "202", "Updated comment text");
        WebDavOperation deleted = client.comments().delete("12345", "202");
        WebDavOperation markedRead = client.comments().markRead("12345", "2026-06-27T12:00:00Z");

        assertEquals("202", created.id());
        assertEquals("New comment", created.message());
        assertEquals(207, updated.statusCode());
        assertEquals(204, deleted.statusCode());
        assertEquals(207, markedRead.statusCode());

        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.POST, http.requests().get(0).method());

        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345/202", http.requests().get(1).uri().toString());
        assertEquals(HttpMethod.PROPPATCH, http.requests().get(1).method());

        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345/202", http.requests().get(2).uri().toString());
        assertEquals(HttpMethod.DELETE, http.requests().get(2).method());

        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345", http.requests().get(3).uri().toString());
        assertEquals(HttpMethod.PROPPATCH, http.requests().get(3).method());
    }

    @Test
    void userStatusGetAndSet() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": {
                      "userId": "temporary",
                      "status": "online",
                      "statusType": "online",
                      "statusIsUserDefined": false,
                      "messageId": null,
                      "message": null,
                      "icon": null,
                      "clearAt": null
                    }
                  }
                }
                """));
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": {
                      "userId": "temporary",
                      "status": "dnd",
                      "statusType": "dnd",
                      "statusIsUserDefined": true,
                      "messageId": null,
                      "message": "Do not disturb",
                      "icon": "⛔",
                      "clearAt": 1719484800
                    }
                  }
                }
                """));
        NextcloudClient client = client(http);

        UserStatusInfo current = client.status().get();
        assertEquals("temporary", current.userId());
        assertEquals("online", current.status());
        assertEquals("online", current.statusType());
        assertEquals(false, current.statusIsUserDefined());

        UserStatusInfo updated = client.status().setStatus("dnd");
        assertEquals("dnd", updated.status());
        assertEquals("dnd", updated.statusType());
        assertEquals(true, updated.statusIsUserDefined());
        assertEquals("⛔", updated.icon());
        assertEquals(1719484800L, updated.clearAt());

        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/user_status", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.GET, http.requests().get(0).method());
        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/user_status/status", http.requests().get(1).uri().toString());
        assertEquals(HttpMethod.PUT, http.requests().get(1).method());
    }

    @Test
    void userStatusMessageMutations() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": {
                      "userId": "temporary",
                      "status": "online",
                      "statusType": "custom",
                      "statusIsUserDefined": true,
                      "messageId": null,
                      "message": "Focusing on MCP",
                      "icon": "💻",
                      "clearAt": 1719490000
                    }
                  }
                }
                """));
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": {
                      "userId": "temporary",
                      "status": "online",
                      "statusType": "meeting",
                      "statusIsUserDefined": true,
                      "messageId": "meeting",
                      "message": "In a meeting",
                      "icon": "📅",
                      "clearAt": null
                    }
                  }
                }
                """));
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": []
                  }
                }
                """));
        NextcloudClient client = client(http);

        UserStatusInfo custom = client.status().setCustomMessage("Focusing on MCP", "💻", 1719490000L);
        assertEquals("Focusing on MCP", custom.message());
        assertEquals("💻", custom.icon());
        assertEquals(1719490000L, custom.clearAt());

        UserStatusInfo predefined = client.status().setPredefinedMessage("meeting", null);
        assertEquals("meeting", predefined.messageId());
        assertEquals("In a meeting", predefined.message());

        boolean cleared = client.status().clearMessage();
        assertTrue(cleared);

        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/user_status/message/custom", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.PUT, http.requests().get(0).method());

        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/user_status/message/predefined", http.requests().get(1).uri().toString());
        assertEquals(HttpMethod.PUT, http.requests().get(1).method());

        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/user_status/message", http.requests().get(2).uri().toString());
        assertEquals(HttpMethod.DELETE, http.requests().get(2).method());
    }

    @Test
    void userStatusPredefinedList() {
        RecordingHttpClient http = new RecordingHttpClient();
        http.enqueue(json("""
                {
                  "ocs": {
                    "meta": {"status": "ok", "statuscode": 200, "message": "OK"},
                    "data": [
                      {
                        "id": "meeting",
                        "icon": "📅",
                        "message": "In a meeting",
                        "clearAt": {
                          "type": "end-of-hour"
                        }
                      },
                      {
                        "id": "commuting",
                        "icon": "🚌",
                        "message": "Commuting",
                        "clearAt": {
                          "type": "end-of-day"
                        }
                      }
                    ]
                  }
                }
                """));
        NextcloudClient client = client(http);

        List<PredefinedStatus> list = client.status().listPredefined();
        assertEquals(2, list.size());
        assertEquals("meeting", list.get(0).id());
        assertEquals("📅", list.get(0).icon());
        assertEquals("In a meeting", list.get(0).message());
        assertEquals("end-of-hour", list.get(0).clearAt().get("type"));

        assertEquals("commuting", list.get(1).id());
        assertEquals("🚌", list.get(1).icon());
        assertEquals("Commuting", list.get(1).message());

        assertEquals("https://cloud.example.com/ocs/v2.php/apps/user_status/api/v1/predefined_statuses", http.requests().get(0).uri().toString());
        assertEquals(HttpMethod.GET, http.requests().get(0).method());
    }

    private static NextcloudClient client(RecordingHttpClient http) {
        return new NextcloudClient(http, NextcloudCredentials.of(
                "main", "https://cloud.example.com/", "temporary", "app-password"));
    }

    private static HttpResponseSpec json(String body) {
        return new HttpResponseSpec(200, Map.of("Content-Type", List.of("application/json")), body.getBytes(StandardCharsets.UTF_8));
    }

    private static HttpResponseSpec xml(String body) {
        return new HttpResponseSpec(207, Map.of("Content-Type", List.of("application/xml")), body.getBytes(StandardCharsets.UTF_8));
    }

    private static HttpResponseSpec empty(int statusCode) {
        return new HttpResponseSpec(statusCode, Map.of(), new byte[0]);
    }

    private static void assertHeader(HttpRequestSpec request, String name, String value) {
        assertEquals(value, request.headers().get(name).getFirst());
    }

    private static String body(HttpRequestSpec request) {
        return new String(request.body(), StandardCharsets.UTF_8);
    }

    private static final class RecordingHttpClient implements HttpClientAdapter {
        private final ArrayDeque<HttpResponseSpec> responses = new ArrayDeque<>();
        private final List<HttpRequestSpec> requests = new ArrayList<>();

        @Override
        public HttpResponseSpec send(HttpRequestSpec request) {
            requests.add(request);
            return responses.removeFirst();
        }

        void enqueue(HttpResponseSpec response) {
            responses.addLast(response);
        }

        List<HttpRequestSpec> requests() {
            return requests;
        }
    }
}
