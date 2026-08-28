package io.github.uriakleahcim.nextcloud.core.id;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record InvocationId(String value) {
    public InvocationId {
        value = Preconditions.requireNonBlank(value, "invocation id");
    }
}
