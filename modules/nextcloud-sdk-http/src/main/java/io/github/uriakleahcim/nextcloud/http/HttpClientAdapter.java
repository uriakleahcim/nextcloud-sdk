package io.github.uriakleahcim.nextcloud.http;

import java.io.IOException;

public interface HttpClientAdapter {
    HttpResponseSpec send(HttpRequestSpec request) throws IOException, InterruptedException;
}
