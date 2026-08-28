package io.github.uriakleahcim.nextcloud.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.uriakleahcim.nextcloud.core.util.Preconditions;
import io.github.uriakleahcim.nextcloud.http.HttpClientAdapter;
import io.github.uriakleahcim.nextcloud.http.HttpResponseSpec;
import io.github.uriakleahcim.nextcloud.http.NextcloudHttpRequestFactory;

public final class NextcloudUserStatusClient extends AbstractNextcloudClient {
    private final OcsParser ocsParser;

    NextcloudUserStatusClient(HttpClientAdapter http, NextcloudHttpRequestFactory requestFactory, OcsParser ocsParser) {
        super(http, requestFactory);
        this.ocsParser = Preconditions.requireNonNull(ocsParser, "ocs parser");
    }

    public UserStatusInfo get() {
        return get(null);
    }

    public UserStatusInfo get(String userId) {
        HttpResponseSpec response = send(requests.getOcs(requests.userStatusPath(userId)));
        return parseUserStatus(ocsParser.data(response, "get user status"));
    }

    public UserStatusInfo setStatus(String statusType) {
        Preconditions.requireNonBlank(statusType, "status type");
        HttpResponseSpec response = send(requests.putOcsForm(
                requests.userStatusStatusPath(),
                Map.of("statusType", statusType.trim())));
        return parseUserStatus(ocsParser.data(response, "set user status"));
    }

    public UserStatusInfo setCustomMessage(String message, String statusIcon, Long clearAt) {
        Preconditions.requireNonBlank(message, "status message");
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("message", message.trim());
        if (statusIcon != null && !statusIcon.isBlank()) {
            fields.put("statusIcon", statusIcon.trim());
        }
        if (clearAt != null) {
            fields.put("clearAt", String.valueOf(clearAt));
        }
        HttpResponseSpec response = send(requests.putOcsForm(
                requests.userStatusMessageCustomPath(),
                fields));
        return parseUserStatus(ocsParser.data(response, "set custom status message"));
    }

    public UserStatusInfo setPredefinedMessage(String messageId, Long clearAt) {
        Preconditions.requireNonBlank(messageId, "message id");
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("messageId", messageId.trim());
        if (clearAt != null) {
            fields.put("clearAt", String.valueOf(clearAt));
        }
        HttpResponseSpec response = send(requests.putOcsForm(
                requests.userStatusMessagePredefinedPath(),
                fields));
        return parseUserStatus(ocsParser.data(response, "set predefined status message"));
    }

    public boolean clearMessage() {
        HttpResponseSpec response = send(requests.deleteOcs(
                requests.userStatusMessagePath()));
        ocsParser.data(response, "clear status message");
        return true;
    }

    public List<PredefinedStatus> listPredefined() {
        HttpResponseSpec response = send(requests.getOcs(
                requests.userStatusPredefinedStatusesPath()));
        JsonNode data = ocsParser.data(response, "list predefined statuses");
        List<PredefinedStatus> results = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                results.add(parsePredefinedStatus(item));
            }
        }
        return List.copyOf(results);
    }

    private UserStatusInfo parseUserStatus(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return new UserStatusInfo(null, null, null, false, null, null, null, null);
        }
        String userId = OcsParser.text(node, "userId", "id");
        String status = OcsParser.text(node, "status");
        String statusType = OcsParser.text(node, "statusType");
        boolean statusIsUserDefined = node.path("statusIsUserDefined").asBoolean(false);
        String messageId = OcsParser.text(node, "messageId");
        String message = OcsParser.text(node, "message");
        String icon = OcsParser.text(node, "icon", "statusIcon");
        Long clearAt = null;
        JsonNode clearAtNode = node.path("clearAt");
        if (!clearAtNode.isMissingNode() && !clearAtNode.isNull()) {
            if (clearAtNode.isNumber()) {
                clearAt = clearAtNode.asLong();
            } else if (clearAtNode.isTextual() && !clearAtNode.asText().isBlank()) {
                try {
                    clearAt = Long.parseLong(clearAtNode.asText().trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return new UserStatusInfo(userId, status, statusType, statusIsUserDefined, messageId, message, icon, clearAt);
    }

    private PredefinedStatus parsePredefinedStatus(JsonNode node) {
        String id = OcsParser.text(node, "id");
        String icon = OcsParser.text(node, "icon");
        String message = OcsParser.text(node, "message");
        Map<String, Object> clearAt = new LinkedHashMap<>();
        JsonNode clearAtNode = node.path("clearAt");
        if (!clearAtNode.isMissingNode() && !clearAtNode.isNull()) {
            if (clearAtNode.isObject()) {
                clearAtNode.fields().forEachRemaining(entry -> {
                    if (entry.getValue().isNumber()) {
                        clearAt.put(entry.getKey(), entry.getValue().numberValue());
                    } else if (entry.getValue().isBoolean()) {
                        clearAt.put(entry.getKey(), entry.getValue().asBoolean());
                    } else if (!entry.getValue().isNull()) {
                        clearAt.put(entry.getKey(), entry.getValue().asText());
                    }
                });
            } else if (clearAtNode.isNumber()) {
                clearAt.put("time", clearAtNode.asLong());
            } else if (clearAtNode.isTextual()) {
                clearAt.put("type", clearAtNode.asText());
            }
        }
        return new PredefinedStatus(id, icon, message, Map.copyOf(clearAt));
    }
}