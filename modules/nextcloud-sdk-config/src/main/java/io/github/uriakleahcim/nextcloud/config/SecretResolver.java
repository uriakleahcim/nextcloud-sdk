package io.github.uriakleahcim.nextcloud.config;

import java.util.Optional;

public interface SecretResolver {
    Optional<String> resolve(String name);
}
