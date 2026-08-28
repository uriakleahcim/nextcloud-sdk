module io.github.uriakleahcim.nextcloud.admin {
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires transitive io.github.uriakleahcim.nextcloud.config;
    requires transitive io.github.uriakleahcim.nextcloud.http;
    requires transitive io.github.uriakleahcim.nextcloud.client;

    exports io.github.uriakleahcim.nextcloud.admin;

    opens io.github.uriakleahcim.nextcloud.admin to com.fasterxml.jackson.databind;
}
