module io.github.uriakleahcim.nextcloud.config {
    requires transitive io.github.uriakleahcim.nextcloud.core;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.dataformat.yaml;
    requires jakarta.validation;

    exports io.github.uriakleahcim.nextcloud.config;
    exports io.github.uriakleahcim.nextcloud.config.validation;

    opens io.github.uriakleahcim.nextcloud.config to com.fasterxml.jackson.databind;
    opens io.github.uriakleahcim.nextcloud.config.validation to com.fasterxml.jackson.databind;
}
