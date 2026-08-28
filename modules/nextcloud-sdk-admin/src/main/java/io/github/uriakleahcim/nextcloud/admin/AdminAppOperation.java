package io.github.uriakleahcim.nextcloud.admin;

public record AdminAppOperation(String endpoint, int statusCode, AdminRiskLevel riskLevel) {
}
