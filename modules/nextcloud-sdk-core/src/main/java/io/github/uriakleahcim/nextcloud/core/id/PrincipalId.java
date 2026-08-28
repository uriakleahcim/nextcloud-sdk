package io.github.uriakleahcim.nextcloud.core.id;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record PrincipalId(String value) {
    public PrincipalId {
        value = Preconditions.requireNonBlank(value, "principal id");
    }
}
