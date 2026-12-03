package io.github.lucasouzadev.minhabancada.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Bean
    RestClient tcgdexRestClient(RestClient.Builder builder, TcgdexProperties props) {
        var http = HttpClient.newBuilder().connectTimeout(props.timeout()).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(props.timeout());
        return builder
                .baseUrl(props.baseUrl() + "/" + props.language())
                .requestFactory(factory)
                .defaultHeader("User-Agent", "minha-bancada-api")
                .build();
    }
}
