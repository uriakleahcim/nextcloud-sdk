module io.github.uriakleahcim.nextcloud.client {
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires transitive io.github.uriakleahcim.nextcloud.config;
    requires transitive io.github.uriakleahcim.nextcloud.http;
    requires java.xml;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;

    exports io.github.uriakleahcim.nextcloud.client;

    opens io.github.uriakleahcim.nextcloud.client to com.fasterxml.jackson.databind;
}
