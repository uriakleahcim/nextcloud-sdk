package io.github.uriakleahcim.nextcloud.client;

public record CommentInfo(
        String id,
        String parentId,
        String topmostParentId,
        Integer childrenCount,
        String message,
        String verb,
        String actorType,
        String actorId,
        String actorDisplayName,
        String creationDateTime,
        String latestChildDateTime,
        Boolean isUnread,
        String href
) {
}