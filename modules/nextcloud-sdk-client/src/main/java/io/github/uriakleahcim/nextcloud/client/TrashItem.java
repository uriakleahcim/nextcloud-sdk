package io.github.uriakleahcim.nextcloud.client;

public record TrashItem(
        String href,
        String trashId,
        String originalLocation,
        String originalName,
        boolean collection,
        Long size,
        String contentType,
        String etag,
        String lastModified,
        Long deletionTime
) {
}
