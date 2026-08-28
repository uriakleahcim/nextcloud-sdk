package io.github.uriakleahcim.nextcloud.core.id;

import io.github.uriakleahcim.nextcloud.core.util.Preconditions;

public record AccountId(String value) {
    public AccountId {
        value = Preconditions.requireNonBlank(value, "account id");
    }
}
