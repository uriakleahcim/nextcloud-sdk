package io.github.uriakleahcim.nextcloud.client;

import java.util.Map;

public record PredefinedStatus(
        String id,
        String icon,
        String message,
        Map<String, Object> clearAt
) {
}