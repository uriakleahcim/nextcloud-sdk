package io.github.uriakleahcim.nextcloud.client;

public record UserStatusInfo(
        String userId,
        String status,
        String statusType,
        boolean statusIsUserDefined,
        String messageId,
        String message,
        String icon,
        Long clearAt
) {
}