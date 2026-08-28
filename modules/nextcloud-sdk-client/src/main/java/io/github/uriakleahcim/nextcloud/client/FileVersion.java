package io.github.uriakleahcim.nextcloud.client;

public record FileVersion(
        String href,
        String fileId,
        String versionId,
        boolean collection,
        Long size,
        String contentType,
        String etag,
        String lastModified,
        Long timestamp
) {
}