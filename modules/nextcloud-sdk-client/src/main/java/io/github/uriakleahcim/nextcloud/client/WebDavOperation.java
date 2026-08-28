package io.github.uriakleahcim.nextcloud.client;

import io.github.uriakleahcim.nextcloud.http.HttpMethod;

public record WebDavOperation(HttpMethod method, String path, int statusCode) {
}
