module io.github.uriakleahcim.nextcloud.tool.runtime {
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires transitive io.github.uriakleahcim.nextcloud.tool.api;
    requires transitive io.github.uriakleahcim.nextcloud.security;
    requires com.fasterxml.jackson.databind;

    exports io.github.uriakleahcim.nextcloud.tool.runtime;

    opens io.github.uriakleahcim.nextcloud.tool.runtime to com.fasterxml.jackson.databind;
}
