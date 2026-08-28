module io.github.uriakleahcim.nextcloud.tool.catalog {
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires transitive io.github.uriakleahcim.nextcloud.tool.api;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;

    exports io.github.uriakleahcim.nextcloud.tool.catalog;

    opens io.github.uriakleahcim.nextcloud.tool.catalog to com.fasterxml.jackson.databind;
}
