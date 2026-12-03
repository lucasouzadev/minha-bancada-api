package io.github.lucasouzadev.minhabancada.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Onde buscar o catálogo e os preços. */
@ConfigurationProperties("app.tcgdex")
public record TcgdexProperties(String baseUrl, String language, Duration timeout) {

    public TcgdexProperties {
        if (baseUrl == null || baseUrl.isBlank()) baseUrl = "https://api.tcgdex.net/v2";
        if (language == null || language.isBlank()) language = "en";
        if (timeout == null) timeout = Duration.ofSeconds(10);
    }
}
