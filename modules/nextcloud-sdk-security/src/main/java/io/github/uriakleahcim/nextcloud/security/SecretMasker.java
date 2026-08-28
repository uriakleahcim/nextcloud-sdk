package io.github.uriakleahcim.nextcloud.security;

import java.util.Collection;

import io.github.uriakleahcim.nextcloud.core.util.StringMasks;

public final class SecretMasker {
    public String mask(String value) {
        return StringMasks.maskPatterns(StringMasks.maskSecret(value));
    }

    public String maskKnownSecrets(String text, Collection<String> secrets) {
        return StringMasks.maskPatterns(StringMasks.maskKnownSecrets(text, secrets));
    }

    public String maskText(String text) {
        return StringMasks.maskPatterns(text);
    }
}
