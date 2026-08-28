package io.github.uriakleahcim.nextcloud.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class HttpHelpersTest {
    @Test
    void basicAuthUsesUtf8UsernameAndPassword() {
        String expected = Base64.getEncoder().encodeToString("michael:app-secret".getBytes(StandardCharsets.UTF_8));

        assertEquals("Basic " + expected, BasicAuth.authorizationHeader("michael", "app-secret"));
    }

    @Test
    void ocsDefaultsIncludeRequiredHeaders() {
        Map<String, List<String>> headers = new HttpHeadersBuilder().ocsJsonDefaults().build();

        assertEquals(List.of("true"), headers.get("OCS-APIRequest"));
        assertTrue(headers.get("Accept").contains("application/json"));
    }

    @Test
    void nextcloudRequestFactoryBuildsSharedOcsAndWebDavRoutes() {
        NextcloudHttpRequestFactory requests = new NextcloudHttpRequestFactory(
                URI.create("https://cloud.example.com/"), "temporary", "app-secret");

        HttpRequestSpec adminUsers = requests.getOcs("/ocs/v1.php/cloud/users", Map.of("search", "temp"));
        HttpRequestSpec userFiles = requests.webDav(
                HttpMethod.PROPFIND, "temporary", "/Codex Scratch", true, Map.of("Depth", "1"), null);
        Map<String, String> updateFields = new LinkedHashMap<>();
        updateFields.put("key", "displayname");
        updateFields.put("value", "tempo");
        HttpRequestSpec updateUser = requests.putOcsForm("/ocs/v1.php/cloud/users/temporary", updateFields);

        HttpRequestSpec trashList = requests.webDavTrash(
                HttpMethod.PROPFIND, "temporary", "", Map.of("Depth", "1"), null);
        HttpRequestSpec trashRestore = requests.webDavTrash(
                HttpMethod.MOVE, "temporary", "deleted.txt.d12345",
                Map.of("Destination", requests.webDavTrashRestoreDestinationUri("temporary", "restored.txt").toString()),
                null);

        HttpRequestSpec versionsList = requests.webDavVersions(
                HttpMethod.PROPFIND, "temporary", "12345", null, Map.of("Depth", "1"), null);
        HttpRequestSpec versionRestore = requests.webDavVersions(
                HttpMethod.MOVE, "temporary", "12345", "1687839201",
                Map.of("Destination", requests.webDavVersionsRestoreDestinationUri("temporary", "file.txt").toString()),
                null);

        HttpRequestSpec commentsList = requests.webDavComments(
                HttpMethod.PROPFIND, "12345", null, Map.of("Depth", "1"), null);
        HttpRequestSpec commentUpdate = requests.webDavComments(
                HttpMethod.PROPPATCH, "12345", "99", Map.of(), "<xml/>".getBytes(StandardCharsets.UTF_8));

        assertEquals("https://cloud.example.com/ocs/v1.php/cloud/users?search=temp", adminUsers.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/files/temporary/Codex%20Scratch/", userFiles.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash", trashList.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/trash/deleted.txt.d12345", trashRestore.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/temporary/restore/restored.txt", trashRestore.headers().get("Destination").getFirst());
        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/versions/12345", versionsList.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/versions/12345/1687839201", versionRestore.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/versions/temporary/restore/file.txt", versionRestore.headers().get("Destination").getFirst());
        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345", commentsList.uri().toString());
        assertEquals("https://cloud.example.com/remote.php/dav/comments/files/12345/99", commentUpdate.uri().toString());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status", requests.userStatusPath());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status/other-user", requests.userStatusPath("other-user"));
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status/status", requests.userStatusStatusPath());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status/message/custom", requests.userStatusMessageCustomPath());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status/message/predefined", requests.userStatusMessagePredefinedPath());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/user_status/message", requests.userStatusMessagePath());
        assertEquals("/ocs/v2.php/apps/user_status/api/v1/predefined_statuses", requests.userStatusPredefinedStatusesPath());
        assertEquals("key=displayname&value=tempo", new String(updateUser.body(), StandardCharsets.UTF_8));
        assertEquals("application/x-www-form-urlencoded", updateUser.headers().get("Content-Type").getFirst());
        assertEquals(BasicAuth.authorizationHeader("temporary", "app-secret"), adminUsers.headers().get("Authorization").getFirst());
    }
}
