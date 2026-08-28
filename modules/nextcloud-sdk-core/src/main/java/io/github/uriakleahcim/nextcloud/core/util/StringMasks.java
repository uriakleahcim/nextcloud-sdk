package io.github.uriakleahcim.nextcloud.core.util;

import java.util.Collection;
import java.util.regex.Pattern;

public final class StringMasks {
    public static final String MASK = "********";

    private static final Pattern BASIC_OR_BEARER_AUTH_PATTERN = Pattern.compile(
            "(?i)(authorization\\s*[:=]\\s*(?:Basic|Bearer)\\s+)([^\\r\\n,\\s]+)");

    private static final Pattern URL_CREDENTIALS_PATTERN = Pattern.compile(
            "(?i)(https?://[^:/\\s]+:)([^@/\\s]+)(@)");

    private static final Pattern KEY_VALUE_SECRET_PATTERN = Pattern.compile(
            "(?i)(password|secret|appPassword|token|apiKey|api_key)\\s*([:=])\\s*([\"']?)([^\"',\\s]+)\\3");

    private StringMasks() {
    }

    public static String maskSecret(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        if (value.length() <= 4) {
            return MASK;
        }
        return value.substring(0, 2) + MASK + value.substring(value.length() - 2);
    }

    public static String maskKnownSecrets(String text, Collection<String> secrets) {
        if (text == null || text.isEmpty() || secrets == null || secrets.isEmpty()) {
            return text;
        }
        String masked = text;
        for (String secret : secrets) {
            if (secret != null && !secret.isBlank()) {
                masked = masked.replace(secret, maskSecret(secret));
            }
        }
        return masked;
    }

    public static String maskPatterns(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String result = BASIC_OR_BEARER_AUTH_PATTERN.matcher(text).replaceAll("$1" + MASK);
        result = URL_CREDENTIALS_PATTERN.matcher(result).replaceAll("$1" + MASK + "$3");
        result = KEY_VALUE_SECRET_PATTERN.matcher(result).replaceAll(match ->
                match.group(1) + match.group(2) + (match.group(3) == null ? "" : match.group(3))
                        + maskSecret(match.group(4))
                        + (match.group(3) == null ? "" : match.group(3)));
        return result;
    }
}
