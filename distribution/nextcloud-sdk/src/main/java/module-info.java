/**
 * JPMS convenience entry point for the full Nextcloud SDK.
 */
module io.github.uriakleahcim.nextcloud.sdk {
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires transitive io.github.uriakleahcim.nextcloud.config;
    requires transitive io.github.uriakleahcim.nextcloud.http;
    requires transitive io.github.uriakleahcim.nextcloud.client;
    requires transitive io.github.uriakleahcim.nextcloud.admin;
    requires transitive io.github.uriakleahcim.nextcloud.security;
    requires transitive io.github.uriakleahcim.nextcloud.tool.api;
    requires transitive io.github.uriakleahcim.nextcloud.tool.catalog;
    requires transitive io.github.uriakleahcim.nextcloud.tool.runtime;
}
